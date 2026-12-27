package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AmountsFixedWhenFloatedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentFiltersFixedWhenFloatedEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PlayersFixedWhenFloatedEffect;
import com.github.laxika.magicalvibes.model.effect.RuleOverSetEffect;
import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Writes into a static rule what the resolving spell or ability fixes as it floats the rule, since the floating copy
 * has no stack entry to read later (CR 608.2h): the amounts of an {@link AmountsFixedWhenFloatedEffect}, the players
 * of a {@link PlayersFixedWhenFloatedEffect} that read the entry ("target opponent"), the values this resolution chose
 * in the filters of a {@link PermanentFiltersFixedWhenFloatedEffect}, the name a
 * {@link SpellsWithChosenNameCantBeCastEffect} is about, what a {@link MustAttackEffect} has to be attacked, what a
 * {@link RuleOverSetEffect}'s set reads, and whose opponents a {@link TargetingRestrictionEffect} is about.
 */
@Service
@RequiredArgsConstructor
public class FloatedRuleFixingService {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    /** {@link #fixed(GameData, StackEntry, CardEffect, CardEffect, Permanent)} of a rule that floats on a player. */
    public CardEffect fixed(GameData gameData, StackEntry entry, CardEffect effect, CardEffect rule) {
        return fixed(gameData, entry, effect, rule, null);
    }

    /**
     * {@code rule} as {@code effect}, resolving from {@code entry}, floats it on {@code affected} ({@code null} for a
     * player): "each of them attacks its owner" names the owner of that one. {@code null} when the rule is about a
     * player, a name or a planeswalker and there is none, so nothing floats.
     */
    public CardEffect fixed(GameData gameData, StackEntry entry, CardEffect effect, CardEffect rule,
                            Permanent affected) {
        CardEffect fixed = rule;
        if (fixed instanceof AmountsFixedWhenFloatedEffect withAmounts) {
            AmountContext context = AmountContext.forStackEntry(entry, entry.getSourcePermanentId() == null
                    ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
            fixed = withAmounts.withAmountsFixed(amount -> amount instanceof Fixed
                    ? amount : new Fixed(amountEvaluationService.evaluate(gameData, amount, context)));
        }
        if (fixed instanceof RuleOverSetEffect overSet && overSet.subject() != null) {
            PermanentPredicate reached = overSet.subject() instanceof PermanentSubject.Except except
                    ? subjectResolutionService.lastingRule(gameData, entry, effect, except)
                    : subjectResolutionService.lastingRule(gameData, entry, effect,
                            (PermanentSubject.ControlledBy) overSet.subject());
            return reached == null ? null
                    : overSet.withSubject(Subjects.controlledBy(Subjects.eachPlayer(), reached));
        }
        if (fixed instanceof PlayersFixedWhenFloatedEffect withPlayers) {
            boolean[] namesNobody = {false};
            fixed = withPlayers.withPlayersFixed(subject -> {
                if (!subject.needsStackEntry()) {
                    return subject;
                }
                List<UUID> players = subjectResolutionService.players(gameData, entry, effect, subject);
                namesNobody[0] |= players.isEmpty();
                return fixedPlayers(players, subject);
            });
            if (namesNobody[0]) {
                return null;
            }
        }
        if (fixed instanceof PermanentFiltersFixedWhenFloatedEffect filtered) {
            fixed = filtered.withFiltersFixed(filter ->
                    subjectResolutionService.bindChosenValues(gameData, entry, effect, filter));
        }
        if (fixed instanceof SpellsWithChosenNameCantBeCastEffect named) {
            return entry.getChosenCardName() == null ? null : named.about(entry.getChosenCardName());
        }
        // "Your opponents" are those of this effect's controller, also on a creature another player controls.
        if (fixed instanceof TargetingRestrictionEffect restriction && restriction.opponentOnly()) {
            return restriction.withOpponentsOf(entry.getControllerId());
        }
        return fixed instanceof MustAttackEffect attack ? withAttackTarget(gameData, entry, effect, attack, affected) : fixed;
    }

    /**
     * {@code attack} with the player or planeswalker it names found; {@code null} when that player has left the game
     * or the planeswalker the battlefield (a new object, CR 400.7), so nothing is required.
     */
    private CardEffect withAttackTarget(GameData gameData, StackEntry entry, CardEffect effect, MustAttackEffect attack,
                                        Permanent affected) {
        if (attack.attackedPermanent() != null) {
            Permanent attacked = subjectResolutionService.permanents(gameData, entry, effect, attack.attackedPermanent())
                    .stream().findFirst().orElse(null);
            return attacked == null ? null : attack.withAttackTarget(attacked.getId());
        }
        if (attack.attackedPlayer() == null) {
            return attack;
        }
        PlayerSubject named = affected != null && attack.attackedPlayer() instanceof PlayerSubject.OwnerOf owner
                && effect instanceof ApplyRuleToPermanentEffect apply && owner.permanent().equals(apply.subject())
                ? Subjects.ownerOf(Subjects.named(affected.getId())) : attack.attackedPlayer();
        UUID playerId = subjectResolutionService.player(gameData, entry, effect, named);
        return playerId == null || !gameData.playerIds.contains(playerId) ? null : attack.withAttackTarget(playerId);
    }

    /** {@code players} as a subject that names them and nobody else; {@code unfixed} when there are none. */
    private static PlayerSubject fixedPlayers(List<UUID> players, PlayerSubject unfixed) {
        if (players.isEmpty()) {
            return unfixed;
        }
        if (players.size() == 1) {
            return Subjects.player(players.getFirst());
        }
        return new PlayerSubject.AllOf(players.stream().map(Subjects::player).toList());
    }
}
