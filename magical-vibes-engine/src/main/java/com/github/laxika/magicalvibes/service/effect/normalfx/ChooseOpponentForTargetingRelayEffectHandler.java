package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentForTargetingRelayEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Resolves Triarch Stalker's non-targeting opponent choice. */
@Component
@RequiredArgsConstructor
public class ChooseOpponentForTargetingRelayEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOpponentForTargetingRelayEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        Permanent source = sourcePermanentId == null
                ? null
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            return;
        }

        List<UUID> opponents = opponentsOf(gameData, entry.getControllerId());
        if (opponents.isEmpty()) {
            return;
        }
        boolean secret = ((ChooseOpponentForTargetingRelayEffect) effect).secret();
        if (opponents.size() == 1) {
            remember(source, opponents.getFirst(), entry.getControllerId(), secret, entry.getGainLink());
            return;
        }

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.ChooseOpponentForTargetingRelay(
                        entry.getControllerId(), sourcePermanentId, entry.getCard().getName(), secret,
                        entry.getGainLink()));
        playerInputService.beginPlayerChoice(gameData, entry.getControllerId(), opponents,
                entry.getCard().getName() + " — choose an opponent.");
    }

    public void completeChoice(GameData gameData, UUID chosenOpponentId,
                               PermanentChoiceContext.ChooseOpponentForTargetingRelay context) {
        if (!opponentsOf(gameData, context.controllerId()).contains(chosenOpponentId)) {
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (source != null) {
            remember(source, chosenOpponentId, context.controllerId(), context.secret(), context.gainLink());
        }
    }

    /**
     * Records the chosen opponent for the abilities the source gained through {@code gainLink} ({@code null}: its own),
     * the ones linked to the relay (CR 607.5a); a secret choice also records who may reveal it.
     */
    private void remember(Permanent source, UUID opponentId, UUID chooserId, boolean secret, String gainLink) {
        source.updateChoices(gainLink, choices -> secret
                ? choices.withPlayersChosen(chooserId, List.of(opponentId))
                : choices.withPlayer(opponentId));
    }

    private List<UUID> opponentsOf(GameData gameData, UUID controllerId) {
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(controllerId))
                .toList();
    }
}
