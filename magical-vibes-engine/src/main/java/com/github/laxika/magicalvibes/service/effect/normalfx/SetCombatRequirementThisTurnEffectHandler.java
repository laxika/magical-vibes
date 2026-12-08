package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.MustAttackIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CombatRequirement;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SetCombatRequirementThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link SetCombatRequirementThisTurnEffect}: stamps the requested transient combat-requirement
 * flag on the targeted permanent. Each branch sets exactly one flag and logs its own wording; the flags
 * themselves are cleared together at end of turn by {@code Permanent.resetModifiers()}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SetCombatRequirementThisTurnEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SetCombatRequirementThisTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (SetCombatRequirementThisTurnEffect) effect;
        if (e.subject().isSet()) {
            resolveForOwnCreatures(gameData, entry, e, e.requirement());
            return;
        }

        // allTargets() is every target of the effect's multi-target group; target() the first; attachedCreature() the
        // Aura's host as it resolves, so moving the Aura in response redirects the requirement.
        boolean everyTarget = e.subject() instanceof PermanentSubject.AllTargets;
        List<Permanent> recipients = subjectResolutionService.permanents(gameData, entry, effect,
                everyTarget ? Subjects.target() : e.subject());
        if (!everyTarget && !(e.subject() instanceof PermanentSubject.ThisWay) && recipients.size() > 1) {
            recipients = recipients.subList(0, 1);
        }
        for (Permanent target : recipients) {
            resolveForTarget(gameData, entry, e, e.requirement(), target);
        }
    }

    private void resolveForTarget(GameData gameData, StackEntry entry, SetCombatRequirementThisTurnEffect effect,
                                  CombatRequirement requirement, Permanent target) {
        switch (requirement) {
            case MUST_ATTACK -> {
                String when = effect.duration() == Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN
                        ? " during its controller's next turn" : " this turn";
                if (effect.attackedPermanent() != null) {
                    // "Attacks [this planeswalker] if able": found as it resolves; once it is gone or can't be
                    // attacked nothing is required (CR 508.1d).
                    Permanent planeswalker = subjectResolutionService.permanents(gameData, entry, effect,
                            effect.attackedPermanent()).stream().findFirst().orElse(null);
                    if (planeswalker == null) {
                        return;
                    }
                    stamp(gameData, entry, target, new MustAttackIfAbleEffect(planeswalker.getId()), effect.duration());
                    gameLogService.append(gameData, GameLog.builder().card(target.getCard()).text(" attacks ")
                            .ref(FaceDownVisibility.ref(gameData, planeswalker)).text(when + " if able.").build());
                    log.info("Game {} - {} must attack {}{}", gameData.id, target.getCard().getName(),
                            planeswalker.getCard().getName(), when);
                    return;
                }
                if (effect.attacked() == null) {
                    stamp(gameData, entry, target, new MustAttackIfAbleEffect(), effect.duration());
                    gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " must attack" + when + " if able."));
                    log.info("Game {} - {} must attack{} if able", gameData.id, target.getCard().getName(), when);
                    return;
                }
                // The creature must attack that player, not their planeswalkers (Alluring Siren's and Dulcet Sirens'
                // rulings); with that player gone or an illegal target nothing is required.
                // "Each of them attacks its owner": the owner of this one of the subject's permanents.
                PlayerSubject attacked = effect.attacked() instanceof PlayerSubject.OwnerOf owner
                        && owner.permanent().equals(effect.subject())
                        ? Subjects.ownerOf(Subjects.named(target.getId())) : effect.attacked();
                UUID playerId = subjectResolutionService.player(gameData, entry, effect, attacked);
                if (playerId == null || !gameData.playerIds.contains(playerId)) {
                    return;
                }
                stamp(gameData, entry, target, new MustAttackIfAbleEffect(playerId), effect.duration());
                String playerName = gameData.playerIdToName.get(playerId);
                gameLogService.append(gameData, GameLog.cardThen(target.getCard(),
                        " must attack " + playerName + when + " if able."));
                log.info("Game {} - {} must attack {}{} if able", gameData.id, target.getCard().getName(),
                        playerName, when);
            }
            case MUST_BLOCK -> {
                stamp(gameData, entry, target, requirement);

                GameText logEntry = GameText.builder().ref(FaceDownVisibility.ref(gameData, target))
                        .text(" blocks this turn if able.").build();
                gameLogService.append(gameData, GameLog.builder().text(logEntry).build());

                log.info("Game {} - {} must block this turn if able", gameData.id, target.getCard().getName());
            }
            case MUST_ATTACK_OR_BLOCK -> {
                // A creature can only attack on its controller's turn and only block on someone
                // else's, so "attacks or blocks this combat" leaves its controller no real choice —
                // resolve the disjunction to whichever half is available this combat.
                boolean controllerIsActivePlayer = gameData.activePlayerId != null
                        && gameData.activePlayerId.equals(gameQueryService.findPermanentController(gameData, target.getId()));
                if (controllerIsActivePlayer) {
                    stamp(gameData, entry, target, CombatRequirement.MUST_ATTACK);
                    gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " attacks this combat if able."));
                } else {
                    stamp(gameData, entry, target, CombatRequirement.MUST_BLOCK);
                    gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " blocks this combat if able."));
                }
                log.info("Game {} - {} attacks or blocks this combat if able (attacking: {})",
                        gameData.id, target.getCard().getName(), controllerIsActivePlayer);
            }
            case MUST_BE_BLOCKED -> {
                stamp(gameData, entry, target, requirement);
                gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " must be blocked this turn if able."));
                log.info("Game {} - {} must be blocked this turn if able", gameData.id, target.getCard().getName());
            }
            case MUST_BE_BLOCKED_BY_ALL -> {
                stamp(gameData, entry, target, requirement);
                gameLogService.append(gameData, GameLog.textCardText("All creatures able to block ", target.getCard(), " this turn do so."));
                log.info("Game {} - all creatures able to block {} this turn do so", gameData.id, target.getCard().getName());
            }
        }
    }

    /**
     * Stamps the requirement on every creature the controller controls, without targeting any of them
     * (Joraga Invocation). The per-creature log lines of the targeted branches would flood the log here,
     * so the sweep appends a single line naming the source instead.
     */
    private void resolveForOwnCreatures(GameData gameData, StackEntry entry, SetCombatRequirementThisTurnEffect effect,
                                        CombatRequirement requirement) {
        int count = 0;
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, effect.subject())) {
            stamp(gameData, entry, permanent, requirement);
            count++;
        }

        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                " applies its combat requirement to " + count + " creature(s)."));
        log.info("Game {} - {} applied {} to {} own creature(s)", gameData.id, entry.getCard().getName(),
                requirement, count);
    }

    /** Puts {@code requirement} on {@code permanent} until end of turn, as a floating effect of the resolving entry. */
    private void stamp(GameData gameData, StackEntry entry, Permanent permanent, CombatRequirement requirement) {
        CardEffect payload = switch (requirement) {
            case MUST_ATTACK -> new MustAttackIfAbleEffect();
            case MUST_BLOCK -> new MustBlockEachCombatEffect();
            case MUST_BE_BLOCKED -> new MustBeBlockedIfAbleEffect();
            case MUST_BE_BLOCKED_BY_ALL -> new MustBeBlockedByAllCreaturesEffect();
            case MUST_ATTACK_OR_BLOCK -> throw new IllegalArgumentException("Resolve attack-or-block to one half first");
        };
        stamp(gameData, entry, permanent, payload, Duration.UNTIL_END_OF_TURN);
    }

    /**
     * Puts the requirement {@code payload} on {@code permanent} for {@code duration}; one for its controller's next turn
     * waits until that turn begins.
     */
    private void stamp(GameData gameData, StackEntry entry, Permanent permanent, CardEffect payload,
                       Duration duration) {
        gameData.addEffectOnPermanent(entry, payload, permanent.getId(), duration);
    }
}
