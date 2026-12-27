package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Which permanent an AI sacrifices for the cost of an activated ability, in a game and in a simulated one. */
public final class AbilitySacrificeChoice {

    private AbilitySacrificeChoice() {
    }

    /**
     * The permanent sacrificed for the cost {@code choice} asks: the one of least mana value, tapped for its mana
     * already before one that could still make some, but never the ability's source while there is another.
     * {@code null} when {@code choice} asks for no such cost or offers only the source.
     */
    public static UUID choose(GameData gameData, GameQueryService gameQueryService,
                              PendingInteraction.PermanentChoice choice) {
        if (!(choice.context() instanceof PermanentChoiceContext.ActivatedAbilityCostChoice asked)
                || !(asked.costEffect() instanceof CostEffect cost) || !cost.sacrificesChosenPermanent()) {
            return null;
        }
        return gameData.playerBattlefields.getOrDefault(choice.playerId(), List.of()).stream()
                .filter(permanent -> choice.validIds().contains(permanent.getId()))
                .filter(permanent -> !permanent.getId().equals(asked.sourcePermanentId()))
                .min(Comparator.<Permanent>comparingInt(
                                permanent -> gameQueryService.getPermanentManaValue(gameData, permanent))
                        .thenComparing(permanent -> !permanent.isTapped()))
                .map(Permanent::getId).orElse(null);
    }
}
