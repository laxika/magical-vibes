package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChampionCreatureEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChampionCreatureEffectHandler implements NormalEffectHandlerBean {

    private final StepDepartureSupport stepDepartureSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChampionCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ChampionCreatureEffect) effect;

        UUID controllerId = entry.getControllerId();
        Card sourceCard = entry.getCard();
        String playerName = gameData.playerIdToName.get(controllerId);

        Permanent sourcePermanent = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : findSourcePermanent(gameData, controllerId, sourceCard);
        if (sourcePermanent != null
                && !controllerId.equals(gameQueryService.findPermanentController(gameData, sourcePermanent.getId()))) {
            // The ability's controller no longer controls the permanent, so it can't sacrifice it and
            // exiling another creature would gain nothing.
            gameLogService.append(gameData, GameLog.text(playerName + " does not control "
                    + sourceCard.getName() + ", so it can't be championed or sacrificed."));
            return;
        }
        List<UUID> validIds = collectValidChampionTargets(gameData, sourcePermanent, controllerId, e.championedSubtypes());

        if (validIds.isEmpty()) {
            if (sourcePermanent != null) {
                gameLogService.append(gameData, GameLog.text(playerName + " controls no other "
                        + championQualityLabel(e.championedSubtypes()) + "."));
                stepDepartureSupport.sacrifice(gameData, entry, effect, sourcePermanent.getId());
                log.info("Game {} - {} sacrificed (no creature to champion)", gameData.id, sourceCard.getName());
            }
            return;
        }

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.ChampionCreature(
                        sourcePermanent != null ? sourcePermanent.getId() : entry.getSourcePermanentId(), controllerId));
        String prompt = "Choose another " + championQualityLabel(e.championedSubtypes())
                + " you control to exile.";
        playerInputService.beginPermanentChoice(gameData, controllerId, validIds, prompt);
    }

    private Permanent findSourcePermanent(GameData gameData, UUID controllerId, Card sourceCard) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return null;
        }
        for (Permanent p : battlefield) {
            if (p.getCard().getId().equals(sourceCard.getId())) {
                return p;
            }
        }
        return null;
    }

    private List<UUID> collectValidChampionTargets(GameData gameData, Permanent sourcePermanent,
                                                   UUID controllerId, List<CardSubtype> championedSubtypes) {
        List<UUID> validIds = new ArrayList<>();
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return validIds;
        }
        for (Permanent p : battlefield) {
            if (isValidChampionTarget(gameData, sourcePermanent, p, championedSubtypes)
                    && !gameQueryService.cantBeChosen(gameData, p)) {
                validIds.add(p.getId());
            }
        }
        return validIds;
    }

    private boolean isValidChampionTarget(GameData gameData, Permanent source, Permanent candidate,
                                          List<CardSubtype> championedSubtypes) {
        if (source != null && candidate.getId().equals(source.getId())) {
            return false;
        }
        if (championedSubtypes.isEmpty()) {
            return gameQueryService.isCreature(gameData, candidate);
        }
        return championedSubtypes.stream()
                        .anyMatch(subtype -> GameQueryService.permanentHasSubtype(candidate, subtype));
    }

    private static String championQualityLabel(List<CardSubtype> championedSubtypes) {
        if (championedSubtypes.isEmpty()) {
            return "creature";
        }
        return championedSubtypes.stream()
                .map(subtype -> subtype.name().toLowerCase())
                .collect(java.util.stream.Collectors.joining(" or "));
    }
}
