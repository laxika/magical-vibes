package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ChooseColorForSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SubtypeChoiceOnEnterEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.ChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * The colour chosen for a permanent ({@link ChoiceContext.PermanentColorChoice}): recorded on it (or on the snapshot of
 * a source that left while its ability resolves), then a creature type it also chooses as it enters is asked
 * ({@link Epilogue#NONE}), or its entering abilities go on unless the colour was chosen by its own resolving ability.
 * State-based actions are then checked, since the colour can at once meet a state trigger's condition (CR 603.8), and
 * the answer ends with {@link Epilogue#MAY_THEN_AUTO_PASS}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermanentColorChoiceContinuation implements ListChoiceContinuation<ChoiceContext.PermanentColorChoice> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final StateBasedActionService stateBasedActionService;

    @Override
    public Set<Class<? extends ChoiceContext.PermanentColorChoice>> contextTypes() {
        return Set.of(ChoiceContext.PermanentColorChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.PermanentColorChoice context,
                         ListAnswer answer) {
        CardColor.valueOf(answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.PermanentColorChoice context,
                          ListAnswer answer) {
        CardColor color = CardColor.valueOf(answer.key());
        UUID permanentId = answer.choice().permanentId();
        UUID etbTargetId = answer.choice().etbTargetId();

        Permanent perm = gameQueryService.findPermanentById(gameData, permanentId);
        if (perm == null && gameData.pendingEffectResolutionEntry != null) {
            Permanent snapshot = gameData.pendingEffectResolutionEntry.getSourcePermanentSnapshot();
            if (snapshot != null && snapshot.getId().equals(permanentId)) {
                snapshot.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, snapshot),
                        choices -> choices.withColor(color).withColorChoiceMade(true));
            }
        }
        if (perm != null) {
            long timestamp = gameData.nextTimestamp();
            perm.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, perm),
                    choices -> choices.withColor(color).withColorChoiceMade(true).withColorTimestamp(timestamp));

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses "
                    + color.name().toLowerCase() + " for ", perm.getCard(), "."));
            log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), color,
                    perm.getCard().getName());

            SubtypeChoiceOnEnterEffect subtypeChoice = perm.getCard()
                    .getStaticEffects().stream()
                    .filter(SubtypeChoiceOnEnterEffect.class::isInstance)
                    .map(SubtypeChoiceOnEnterEffect.class::cast)
                    .findFirst()
                    .orElse(null);
            if (subtypeChoice != null && perm.getChosenSubtype() == null) {
                playerInputService.beginSubtypeChoice(gameData, player.getId(), perm.getId(), subtypeChoice);
                return Epilogue.NONE;
            }
            // A color chosen while the source's own triggered ability resolves ("draw a card, then choose a
            // color") is the end of that ability; the entry effects must not run a second time.
            boolean chosenByResolvingEffect = gameData.pendingEffectResolutionEntry != null
                    && gameData.pendingEffectResolutionEntry.getEffectsToResolve().stream()
                    .anyMatch(ChooseColorForSourceEffect.class::isInstance);
            if (!chosenByResolvingEffect) {
                battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), perm.getCard(),
                        etbTargetId, false);
            }
        }

        stateBasedActionService.performStateBasedActions(gameData);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
