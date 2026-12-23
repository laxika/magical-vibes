package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.input.ChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * A player chooses a creature type for a permanent: as it enters or before it enters (Adaptive Automaton, Brass
 * Herald), secretly for its source ("secretly choose a creature type"), at the game's start, or to write on
 * their buddy list. The type is recorded on the permanent or the list, and the permanent's enter abilities that read
 * it run once it is chosen.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubtypeChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final PreEntryChoiceSupport preEntryChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.SubtypeChoice.class, ChoiceContext.SourceSubtypeChoice.class,
                ChoiceContext.BuddyListChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        CardSubtype.valueOf(answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        CardSubtype subtype = CardSubtype.valueOf(answer.key());
        return switch (context) {
            case ChoiceContext.SubtypeChoice choice -> permanentSubtype(gameData, player, subtype, choice);
            case ChoiceContext.SourceSubtypeChoice choice -> sourceSubtype(gameData, player, subtype, choice);
            case ChoiceContext.BuddyListChoice choice -> {
                gameData.addBuddy(choice.playerId(), subtype);
                gameData.rerunCurrentEffectAfterInteraction = false;
                gameLogService.append(gameData, GameLog.text(
                        player.getUsername() + " writes " + subtype.getDisplayName() + " on their buddy list."));
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            default -> throw new IllegalStateException("Not a creature type choice: " + context);
        };
    }

    private Epilogue permanentSubtype(GameData gameData, Player player, CardSubtype subtype,
                                      ChoiceContext.SubtypeChoice ctx) {
        if (ctx.entryRequest() != null) {
            // Asked before it enters: the entering permanent enters with the chosen type.
            Permanent entering = ctx.entryRequest().permanent();
            entering.setChosenSubtype(subtype);
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses "
                    + subtype.getDisplayName() + " for ", entering.getCard(), "."));
            log.info("Game {} - {} chooses creature type {} for {} as it enters", gameData.id,
                    player.getUsername(), subtype, entering.getCard().getName());
            preEntryChoiceSupport.resumeEntry(gameData, ctx.entryRequest());
            return Epilogue.NONE;
        }

        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, perm.getId());
            if (controllerId == null) {
                controllerId = player.getId();
            }
            if (ctx.buddyListChoice()) {
                gameData.addBuddy(controllerId, subtype);
                perm.setBuddyListChoiceMade(true);
                gameData.rerunCurrentEffectAfterInteraction = false;
            } else {
                perm.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, perm),
                        choices -> choices.withSubtype(subtype));
            }

            String choiceDescription = ctx.buddyListChoice()
                    ? player.getUsername() + " writes " + subtype.getDisplayName() + " on their buddy list."
                    : player.getUsername() + " chooses " + subtype.getDisplayName() + " for ";
            gameLogService.append(gameData, ctx.buddyListChoice()
                    ? GameLog.text(choiceDescription)
                    : GameLog.textCardText(choiceDescription, perm.getCard(), "."));
            log.info("Game {} - {} chooses creature type {} for {}", gameData.id, player.getUsername(), subtype,
                    perm.getCard().getName());

            // The subtype choice deferred the permanent's ETB triggers (they were skipped while input was pending).
            // Now that the type is chosen, process them — e.g. Brass Herald's "reveal the top four cards" trigger,
            // which reads the chosen type from the permanent. A land played this way was played as its land-play
            // site finished its entering, before this choice.
            battlefieldEntryService.processCreatureETBEffects(gameData, controllerId, perm.getCard(), null, true);
        }
        return ctx.continueGameStart() ? Epilogue.START_GAME : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue sourceSubtype(GameData gameData, Player player, CardSubtype subtype,
                                   ChoiceContext.SourceSubtypeChoice ctx) {
        Permanent source = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (source != null) {
            source.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, source),
                    choices -> choices.withSubtypeChosenSecretly(player.getId(), subtype));
            log.info("Game {} - {} secretly chooses creature type {} for {}", gameData.id,
                    player.getUsername(), subtype, source.getCard().getName());
            if (gameData.pendingEffectResolutionEntry == null) {
                battlefieldEntryService.processCreatureETBEffects(
                        gameData, player.getId(), source.getCard(), null, true);
            }
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
