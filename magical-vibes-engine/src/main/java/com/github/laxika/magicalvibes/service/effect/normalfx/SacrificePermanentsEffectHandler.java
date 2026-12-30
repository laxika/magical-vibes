package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves "[players] sacrifice [permanents]" by finding who could sacrifice what and making
 * {@link SacrificePermanentsEffect#followingSteps} the resolution's next steps: the choice, when a player has more than
 * they must sacrifice, and the sacrifice of all of it at once (CR 101.4). The players come from
 * {@code SubjectResolutionService}; the steps name the permanents, as a step put next has no target group of its own.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SacrificePermanentsEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SacrificePermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (SacrificePermanentsEffect) effect;
        List<UUID> players = subjectResolutionService.players(gameData, entry, e, e.player());
        if (e.upToCount() && players.size() > 1) {
            throw new IllegalStateException("An up-to-count sacrifice names one player: " + e.player());
        }
        List<PermanentPredicate> candidates = new ArrayList<>();
        boolean chooses = false;
        int counted = 0;
        for (UUID playerId : players) {
            // Read before anything is sacrificed, so "sacrifices that many" is the earlier sacrifice step's (CR 608.2c).
            int count = sacrificeCount(gameData, entry, e, playerId);
            if (count <= 0 || isSacrificeProtected(gameData, entry, playerId)) {
                continue;
            }
            List<UUID> theirs = sacrificeCandidates(gameData, entry, e, playerId);
            if (theirs.isEmpty()) {
                String nothing = gameData.playerIdToName.get(playerId)
                        + (e.filter() instanceof PermanentIsCreaturePredicate ? " has no creatures"
                        : gameData.playerBattlefields.getOrDefault(playerId, List.of()).isEmpty() ? " has no permanents"
                        : " has no matching permanents") + " to sacrifice.";
                gameLogService.append(gameData, GameLog.text(nothing));
                log.info("Game {} - {}", gameData.id, nothing);
                continue;
            }
            counted = count;
            chooses |= e.upToCount() || theirs.size() > count;
            theirs.forEach(id -> candidates.add(new PermanentIsSpecificPermanentPredicate(id)));
        }
        if (candidates.isEmpty()) {
            entry.recordDepartures(List.of());
            return;
        }
        if (gameData.resolvingEntry != entry || entry.getResolvingEffectIndex() < 0) {
            throw new IllegalStateException("A sacrifice is resolved by the steps after it: " + entry.getCard().getName());
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), e.followingSteps(
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAnyOfPredicate(candidates)), chooses, counted),
                false);
    }

    public boolean hasLegalSacrificeChoice(GameData gameData, StackEntry entry,
            SacrificePermanentsEffect effect, UUID playerId) {
        int count = sacrificeCount(gameData, entry, effect, playerId);
        if (count <= 0) {
            return false;
        }
        int matchingCount = sacrificeCandidates(gameData, entry, effect, playerId).size();
        return effect.upToCount() ? matchingCount > 0 : matchingCount >= count;
    }

    /**
     * The permanents {@code playerId} could sacrifice for {@code effect}: those they control matching its filter that
     * can be sacrificed (CR 608.2d); none while the effect can't make them sacrifice.
     */
    public List<UUID> sacrificeCandidates(GameData gameData, StackEntry entry, SacrificePermanentsEffect effect,
            UUID playerId) {
        if (playerId == null || !gameData.playerIds.contains(playerId)
                || isSacrificeProtected(gameData, entry, playerId)) {
            return List.of();
        }
        FilterContext filterContext = filterContextFor(gameData, entry);
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(p, effect.filter(), filterContext))
                .filter(p -> !gameQueryService.cantBeChosenToSacrifice(gameData, p, effect.filter()))
                .map(Permanent::getId)
                .toList();
    }

    /**
     * Returns {@code true} when this effect belongs to an opponent of {@code playerId} and that
     * player can't be caused to sacrifice permanents by opponents' spells and abilities (Sigarda,
     * Host of Herons). Such a player is simply skipped — no prompt, no log entry.
     */
    private boolean isSacrificeProtected(GameData gameData, StackEntry entry, UUID playerId) {
        return !gameQueryService.canEffectCauseSacrifice(gameData, playerId, entry.getControllerId());
    }

    /**
     * How many permanents {@code e} has {@code sacrificingPlayerId} sacrifice. With
     * {@code countPerSacrificingPlayer} the amount is evaluated from that player's perspective, so a
     * {@code CountScope.CONTROLLER} amount
     * counts that player's own permanents ("for each white permanent they control") and a step result read
     * per player reads theirs ({@code AmountThisWay.notPaidFor()}).
     */
    public int sacrificeCount(GameData gameData, StackEntry entry, SacrificePermanentsEffect e,
            UUID sacrificingPlayerId) {
        Permanent source = resolveSourcePermanent(gameData, entry);
        AmountContext context = AmountContext.forStackEntry(entry, source);
        if (e.countPerSacrificingPlayer()) {
            // Re-pointed at the sacrificing player, still reading the resolving entry ("for each [object] they didn't
            // pay for": an earlier step's result).
            context = context.withControllerId(sacrificingPlayerId);
        }
        return amountEvaluationService.evaluate(gameData, e.count(), context);
    }

    /**
     * Builds a filter context so source-relative predicates (e.g.
     * {@code PermanentNotPredicate(PermanentIsSourceCardPredicate)} for "other than this creature")
     * resolve correctly. Prefer the permanent's original (front-face) card id so DFC transforms
     * still exclude the source.
     * A {@code PermanentIsTargetCardPredicate} reads the card a rider was handed in the entry's target cards (Feast of
     * Worms' destroyed land) or, failing that, the entry's own target permanent (Hotel of Fears: "Put X +1/+1 counters
     * on target creature you control ... Then sacrifice another creature").
     */
    FilterContext filterContextFor(GameData gameData, StackEntry entry) {
        Permanent source = resolveSourcePermanent(gameData, entry);
        UUID sourceCardId = source != null && source.getOriginalCard() != null
                ? source.getOriginalCard().getId()
                : (entry.getCard() != null ? entry.getCard().getId() : null);
        UUID targetCardId = entry.getTargetCardIds() == null || entry.getTargetCardIds().isEmpty()
                ? targetPermanentCardId(gameData, entry)
                : entry.getTargetCardIds().getFirst();
        return FilterContext.of(gameData)
                .withSourceCardId(sourceCardId)
                .withSourceControllerId(entry.getControllerId())
                .withSourcePermanentSnapshot(source)
                .withSourcePermanentId(source != null ? source.getId() : entry.getSourcePermanentId())
                .withTargetCardId(targetCardId)
                .withTriggeringPermanentId(entry.getTriggeringPermanentId())
                .withTriggeringPermanentSnapshot(entry.getTriggeringPermanentSnapshot());
    }

    private UUID targetPermanentCardId(GameData gameData, StackEntry entry) {
        Permanent target = entry.getTargetId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getTargetId())
                : null;
        return target != null ? target.getOriginalCard().getId() : null;
    }

    private Permanent resolveSourcePermanent(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        if (source == null) {
            source = entry.getSacrificedPermanentSnapshot();
        }
        return source;
    }
}
