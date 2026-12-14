package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUnlessPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link CreaturesCantAttackControllerUntilNextTurnEffect}: the attacking and protected players are found as it
 * resolves, and each protected player gets a floating {@link CreaturesCantAttackControllerUnlessPredicateEffect}
 * (exempting the effect's exempt creatures, else none) naming each attacking player, or every player, for the effect's
 * duration; "during their next turn" lasts through the end of that attacking player's next turn. A ban on named creatures
 * floats one {@link #banOn ban on each creature} for each protected player instead.
 */
@Component
@RequiredArgsConstructor
public class CreaturesCantAttackControllerUntilNextTurnEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreaturesCantAttackControllerUntilNextTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var ban = (CreaturesCantAttackControllerUntilNextTurnEffect) effect;
        if (ban.creatures() != null) {
            banCreatures(gameData, entry, ban);
            return;
        }
        List<UUID> attackers = ban.attackers() == null ? Arrays.asList((UUID) null)
                : subjectResolutionService.players(gameData, entry, ban, ban.attackers());
        for (UUID protectedPlayerId : subjectResolutionService.players(gameData, entry, ban, ban.protectedPlayers())) {
            for (UUID attackingPlayerId : attackers) {
                if (protectedPlayerId.equals(attackingPlayerId)) {
                    continue;
                }
                // "During their next turn": the duration's "your" is the attacking player's.
                UUID durationOwnerId = ban.duringAttackersNextTurn() ? attackingPlayerId : entry.getControllerId();
                gameData.addFloatingEffect(new FloatingContinuousEffect(
                        UUID.randomUUID(), FaceDownVisibility.ref(gameData, entry).renderPublic(),
                        entry.getSourcePermanentId(),
                        durationOwnerId,
                        new CreaturesCantAttackControllerUnlessPredicateEffect(
                                ban.exemption() != null ? ban.exemption()
                                        : new PermanentNotPredicate(new PermanentTruePredicate()),
                                ban.protectsPlaneswalkers(),
                                attackingPlayerId, ban.protectsPermanents()),
                        null, protectedPlayerId, null, ban.duration(), 0L));
            }
        }
    }

    /**
     * "Each of those creatures can't attack [protected players]": a ban on each creature named as it resolves, for each
     * protected player. "For as long as it has a [kind] counter on it" binds each ban to that creature having such a
     * counter since the last time it had none, so it ends for good once the counter is gone (CR 611.2b); a creature with
     * none isn't banned.
     */
    private void banCreatures(GameData gameData, StackEntry entry, CreaturesCantAttackControllerUntilNextTurnEffect ban) {
        List<UUID> protectedPlayers = subjectResolutionService.players(gameData, entry, ban, ban.protectedPlayers());
        String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        for (Permanent creature : subjectResolutionService.permanents(gameData, entry, ban, ban.creatures())) {
            PermanentPredicate scope = null;
            if (ban.whileCounterRemains() != null) {
                if (creature.getCounterCount(ban.whileCounterRemains()) <= 0) {
                    continue;
                }
                scope = new PermanentAllOfPredicate(List.of(
                        new PermanentIsSpecificPermanentPredicate(creature.getId()),
                        new PermanentHasCountersPredicate(ban.whileCounterRemains(), creature
                                .getLastCounterRemovalVersions().getOrDefault(ban.whileCounterRemains(), 0L))));
            }
            for (UUID protectedPlayerId : protectedPlayers) {
                gameData.addFloatingEffect(banOn(sourceName, entry.getSourcePermanentId(), entry.getControllerId(),
                        creature.getId(), protectedPlayerId, ban.protectsPlaneswalkers(), ban.duration(), scope));
            }
        }
    }

    /**
     * The floating ban on the creature {@code creatureId} attacking {@code protectedPlayerId} (and, when
     * {@code protectsPlaneswalkers}, planeswalkers they control), read by {@code AttackLegalityService} whenever attackers
     * are declared (CR 508.1c). It follows that creature whoever controls it. With a {@code scope} it applies only while
     * the creature matches it, and ends for good once it no longer does; {@code null} for none.
     */
    public static FloatingContinuousEffect banOn(String sourceName, UUID sourcePermanentId, UUID controllerId,
                                                 UUID creatureId, UUID protectedPlayerId,
                                                 boolean protectsPlaneswalkers, Duration duration,
                                                 PermanentPredicate scope) {
        return new FloatingContinuousEffect(UUID.randomUUID(), sourceName, sourcePermanentId, controllerId,
                new CreaturesCantAttackControllerUnlessPredicateEffect(
                        new PermanentNotPredicate(new PermanentTruePredicate()), protectsPlaneswalkers),
                creatureId, protectedPlayerId, scope, duration, 0L, scope != null);
    }
}
