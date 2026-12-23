package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseTwoCreaturesByPowerDifferenceEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChooseTwoCreaturesByPowerDifferenceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final PlayerInteractionSupport playerInteractionSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseTwoCreaturesByPowerDifferenceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> creatureIds = gameData.playerBattlefields
                .getOrDefault(entry.getControllerId(), List.of())
                .stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .map(Permanent::getId)
                .toList();

        if (creatureIds.isEmpty()) {
            return;
        }
        if (creatureIds.size() < 2) {
            return;
        }

        playerInputService.beginMultiPermanentChoice(gameData, entry.getControllerId(), creatureIds, 2,
                new MultiPermanentChoiceContext.ChooseTwoCreaturesByPowerDifference(),
                "Choose exactly two creatures you control.");
    }

    public void completeChoice(GameData gameData, List<UUID> permanentIds, StackEntry entry) {
        List<Permanent> chosen = permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(permanent -> permanent != null)
                .toList();
        if (chosen.isEmpty()) {
            return;
        }

        int x = chosen.size() == 2
                ? Math.abs(gameQueryService.getEffectivePower(gameData, chosen.get(0))
                        - gameQueryService.getEffectivePower(gameData, chosen.get(1)))
                : 0;
        playerInteractionSupport.applyDrawCards(gameData, entry.getControllerId(), x);

        String sourceCardName = entry.getCard() != null ? entry.getCard().getName() : "Spry and Mighty";
        for (Permanent permanent : chosen) {
            gameData.addPowerToughnessBoost(entry, permanent.getId(), x, x);
            Set<Keyword> gained = GainableAbilities.keywords(gameQueryService, gameData, permanent,
                    Set.of(Keyword.TRAMPLE));
            if (!gained.isEmpty()) {
                gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), sourceCardName, null,
                        entry.getControllerId(), new GrantKeywordEffect(gained, Subjects.target()), permanent.getId(),
                        null, null, Duration.UNTIL_END_OF_TURN, 0));
            }
        }
    }
}
