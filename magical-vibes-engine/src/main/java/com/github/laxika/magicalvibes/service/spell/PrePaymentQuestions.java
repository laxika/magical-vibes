package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Asks, once a cost is validated and before any of it is paid, which death replacement applies to each permanent the
 * payment sacrifices (CR 616.1): for a cast, a plot and turning a permanent face up. What was asked about stops there
 * and is made again once every answer is in; its payments then consume the answers.
 */
@Component
@RequiredArgsConstructor
public class PrePaymentQuestions {

    private final LifeSupport lifeSupport;
    @Lazy private final DepartureService departureService;

    /**
     * Asks, through {@link DepartureService#askBeforePayment}, the death replacement questions of the permanents
     * {@code player} controls among {@code sacrificeIds} and of the Lich's Duel Masteries that the cost's
     * {@code lifePayments} separate life payments would sacrifice instead (paying life is losing it, CR 119.4), unless
     * the payment can't be stopped and made again: while something resolves, a resolution is parked or a rerun window
     * is open, except for a cast the cast session makes during a resolution ({@link CastSource#resolution()}), which it
     * makes again once they are answered ({@link CastSessionService#completeResolutionCast}).
     *
     * @return whether a question was asked
     */
    public boolean ask(GameData gameData, Player player, Set<UUID> sacrificeIds, int lifePayments) {
        Set<UUID> asked = withLifePayments(gameData, player, sacrificeIds, lifePayments);
        boolean sessionResolutionCast = gameData.castSource != null && gameData.castSource.resolution() != null;
        if (asked.isEmpty() || !sessionResolutionCast && (gameData.currentlyResolvingControllerId != null
                || gameData.pendingEffectResolutionEntry != null || gameData.deathReplacementsCanRerunEffect)) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(player.getId(), List.of());
        List<DepartureIntent> intents = asked.stream()
                .filter(id -> battlefield.stream().anyMatch(permanent -> permanent.getId().equals(id)))
                .map(DepartureIntent::sacrifice)
                .toList();
        if (intents.isEmpty()) {
            return false;
        }
        UUID previousCauseControllerId = gameData.currentlyResolvingControllerId;
        try {
            gameData.currentlyResolvingControllerId = player.getId();
            return departureService.askBeforePayment(gameData, DepartureBatch.of(intents));
        } finally {
            gameData.currentlyResolvingControllerId = previousCauseControllerId;
        }
    }

    /**
     * {@code sacrificeIds} and the Lich's Duel Mastery sacrifices that {@code lifePayments} separate life payments by
     * {@code player} would cause instead of losing that life (CR 119.4,
     * {@link LifeSupport#successiveLifeLossSacrifices}).
     */
    private Set<UUID> withLifePayments(GameData gameData, Player player, Set<UUID> sacrificeIds,
                                       int lifePayments) {
        List<DepartureIntent> sacrifices = lifePayments > 0
                ? lifeSupport.successiveLifeLossSacrifices(gameData, player.getId(), lifePayments) : List.of();
        if (sacrifices.isEmpty()) {
            return sacrificeIds;
        }
        Set<UUID> ids = new LinkedHashSet<>(sacrificeIds);
        sacrifices.forEach(sacrifice -> ids.add(sacrifice.permanentId()));
        return ids;
    }
}
