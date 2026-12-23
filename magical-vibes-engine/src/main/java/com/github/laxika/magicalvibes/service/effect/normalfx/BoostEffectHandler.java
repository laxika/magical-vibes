package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Resolves {@link BoostEffect}: each permanent its subject names gets a floating layer-7c boost (CR 613.4c) for the
 * effect's duration (CR 611.2a), and the keywords, the amounts found once as the effect is applied (CR 608.2h).
 *
 * <ul>
 *   <li>{@link BoostEffect.AmountsRead#BOOSTED}: the one permanent the subject names (nothing if it left, CR 400.7),
 *       the amounts read with it as their source.</li>
 *   <li>{@link BoostEffect.AmountsRead#EACH_BOOSTED}: each creature the subject names, found once (CR 611.2c), the
 *       amounts read once for each with it as their source.</li>
 *   <li>{@link BoostEffect.AmountsRead#SOURCE}: the amounts read from the effect's source, live or as it last existed;
 *       a target subject boosts each of the effect's targets still there (CR 608.2b), "[permanents] a player
 *       controls" each permanent its filter names, any other subject the creatures it names, found once
 *       (CR 611.2c); a mass boost ({@link BoostEffect#isMassBoost()}) logs one summary line.</li>
 * </ul>
 *
 * <p>A boost "for as long as this remains tapped" does nothing if its source untapped before it resolved
 * (CR 611.2b); once applied, it ends as the source untaps or leaves ({@code DurationClock}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BoostEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final DurationClock durationClock;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BoostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var boost = (BoostEffect) effect;
        if (!durationClock.begins(gameData, entry, boost.duration())) {
            return;
        }
        if (boost.amountsRead() == BoostEffect.AmountsRead.BOOSTED) {
            Permanent boosted = subjectResolutionService.permanent(gameData, entry, effect, boost.subject());
            if (boosted == null) {
                return;
            }
            applyBoostReadingItself(gameData, entry, boosted, boost);
            return;
        }
        if (boost.amountsRead() == BoostEffect.AmountsRead.EACH_BOOSTED) {
            for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, boost.subject())) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    applyBoostReadingItself(gameData, entry, permanent, boost);
                }
            }
            return;
        }

        // Counting contexts ("you control", "this creature's power") refer to the effect's source, not the boosted
        // creature: the source as it is, or as it last existed (CR 608.2h).
        AmountContext ctx = AmountContext.forStackEntry(entry,
                gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
        int powerBoost = amountEvaluationService.evaluate(gameData, boost.powerBoost(), ctx);
        int toughnessBoost = amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), ctx);

        if (!(boost.subject() instanceof PermanentSubject.Target)) {
            // The target and the creatures named with it, or a set, found once as the effect resolves (CR 611.2c).
            // "Creatures you control" is limited to creatures by its own filter; "Wizards you control" names noncreature
            // Wizards too, and their bonus applies once they become creatures (CR 109.2, 208.3a).
            boolean setNamesItsKinds = namesItsKinds(boost.subject());
            int count = 0;
            for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, boost.subject())) {
                if (setNamesItsKinds || gameQueryService.isCreature(gameData, permanent)) {
                    applyBoost(gameData, entry, permanent, boost, powerBoost, toughnessBoost, !boost.isMassBoost());
                    count++;
                }
            }
            if (boost.isMassBoost()) {
                gameLogService.append(gameData, GameLog.builder()
                        .card(entry.getCard())
                        .text(String.format(" gives %+d/%+d to %d permanent(s) %s.", powerBoost, toughnessBoost, count,
                                durationText(boost.duration())))
                        .build());
            }
            return;
        }

        // Each target of this effect's target group, or the whole flat list when the effect isn't bound to a group.
        List<UUID> targetIds = boost.targetGroup() >= 0
                ? entry.targetsForGroup(boost.targetGroup())
                : entry.targetsForEffect(effect);
        if (targetIds.isEmpty() && boost.targetGroup() < 0 && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                applyBoost(gameData, entry, target, boost, powerBoost, toughnessBoost);
            }
        }
    }

    /** Whether {@code subject} is "[kind] you control", alone or together with others ("Alandra and Drakes you control"). */
    private static boolean namesItsKinds(PermanentSubject subject) {
        return subject instanceof PermanentSubject.ControlledBy || subject instanceof PermanentSubject.AllOf all
                && all.subjects().stream().anyMatch(BoostEffectHandler::namesItsKinds);
    }

    /** {@code boost} applied to {@code target} alone, its amounts read from the entry's source (positional boosts). */
    void resolveForTarget(GameData gameData, StackEntry entry, Permanent target, BoostEffect boost) {
        AmountContext ctx = AmountContext.forStackEntry(entry,
                gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
        applyBoost(gameData, entry, target, boost,
                amountEvaluationService.evaluate(gameData, boost.powerBoost(), ctx),
                amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), ctx));
    }

    /** {@code boost} applied to {@code boosted}, its amounts read once with {@code boosted} as their source. */
    private void applyBoostReadingItself(GameData gameData, StackEntry entry, Permanent boosted, BoostEffect boost) {
        AmountContext ctx = AmountContext.forStackEntry(entry, boosted);
        applyBoost(gameData, entry, boosted, boost,
                amountEvaluationService.evaluate(gameData, boost.powerBoost(), ctx),
                amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), ctx));
    }

    private void applyBoost(GameData gameData, StackEntry entry, Permanent boosted, BoostEffect boost,
                            int powerBoost, int toughnessBoost) {
        applyBoost(gameData, entry, boosted, boost, powerBoost, toughnessBoost, true);
    }

    private void applyBoost(GameData gameData, StackEntry entry, Permanent boosted, BoostEffect boost,
                            int powerBoost, int toughnessBoost, boolean logged) {
        gameData.addPowerToughnessBoost(FaceDownVisibility.ref(gameData, entry).renderPublic(),
                entry.getSourcePermanentId(),
                entry.getControllerId(), boosted.getId(), powerBoost, toughnessBoost, boost.duration());
        Set<Keyword> gained = GainableAbilities.keywords(gameQueryService, gameData, boosted, boost.keywords());
        if (!gained.isEmpty()) {
            gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(gained, Subjects.target()),
                    boosted.getId(), boost.duration());
        }

        boolean onlyGivesPreventedKeywords = !boost.keywords().isEmpty() && gained.isEmpty()
                && powerBoost == 0 && toughnessBoost == 0;
        if (logged && !onlyGivesPreventedKeywords) {
            gameLogService.append(gameData, GameLog.builder()
                    .card(boosted.getCard())
                    .text(logText(boost.duration(), gained, powerBoost, toughnessBoost))
                    .build());
        }
        log.info("Game {} - {} gets {}/{}", gameData.id, boosted.getCard().getName(), powerBoost, toughnessBoost);
    }

    private static String logText(Duration duration, Set<Keyword> gained, int powerBoost, int toughnessBoost) {
        List<String> parts = new ArrayList<>();
        if (gained.isEmpty() || powerBoost != 0 || toughnessBoost != 0) {
            parts.add(String.format("gets %+d/%+d", powerBoost, toughnessBoost));
        }
        if (!gained.isEmpty()) {
            parts.add("gains " + gained.stream()
                    .map(BoostEffectHandler::keywordName)
                    .sorted()
                    .collect(Collectors.joining(" and ")));
        }
        return " " + String.join(" and ", parts) + " " + durationText(duration) + ".";
    }

    private static String durationText(Duration duration) {
        if (Duration.UNTIL_END_OF_COMBAT.equals(duration)) {
            return "until end of combat";
        }
        if (Duration.UNTIL_YOUR_NEXT_TURN.equals(duration)) {
            return "until your next turn";
        }
        if (duration.asLongAs() != null && duration.asLongAs().needsSourceTapped()) {
            return "for as long as its source remains tapped";
        }
        return Duration.PERMANENT.equals(duration) ? "indefinitely" : "until end of turn";
    }

    private static String keywordName(Keyword keyword) {
        String name = keyword.name();
        return name.charAt(0) + name.substring(1).toLowerCase().replace('_', ' ');
    }
}
