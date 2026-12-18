package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * The life payment of a spell cast during a resolution for an alternative cost that costs life (a madness cost paid
 * with life): the death replacement questions that payment asks before anything is paid (CR 601.2h, 616.1).
 */
@Component
public class AlternativeCostPaymentSupport {

    private final LifeSupport lifeSupport;
    @Autowired
    @Lazy
    private DepartureService departureService;

    public AlternativeCostPaymentSupport(LifeSupport lifeSupport) {
        this.lifeSupport = lifeSupport;
    }

    /**
     * CR 601.2h and CR 616.1: before a cast pays {@code lifeCost} life, asks the death replacement questions of the
     * Lich's Duel Mastery that payment would sacrifice instead (paying life is losing it, CR 119.4). When one is asked,
     * nothing is paid and {@code replay} is stored; it is completed again once every answer is in, and the life
     * payment's sacrifice consumes the answers.
     *
     * @return {@code true} when the cast stopped to ask
     */
    public boolean asksLifeCostFirst(GameData gameData, UUID casterId, int lifeCost,
                                     GameData.DeathReplacementChoiceReplay replay) {
        List<DepartureIntent> sacrifices = lifeCost > 0
                ? lifeSupport.successiveLifeLossSacrifices(gameData, casterId, 1) : List.of();
        if (sacrifices.isEmpty() || !departureService.askBeforePayment(gameData, DepartureBatch.of(sacrifices))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = replay;
        return true;
    }
}
