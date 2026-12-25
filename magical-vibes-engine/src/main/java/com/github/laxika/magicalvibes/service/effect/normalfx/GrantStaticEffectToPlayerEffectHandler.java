package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AmountsFixedWhenFloatedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEscapeToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PlayersFixedWhenFloatedEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectPlayerDamageToSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Floats the granted static effect on each player the grant names, for its duration; a source-linked duration keeps
 * the source on the floating effect so the duration clock can end it, and so does a granted effect that names its
 * source ("this creature"), so its reader can find it. The amounts of an {@link AmountsFixedWhenFloatedEffect} are
 * evaluated once, as the effect begins, and the float keeps those numbers (CR 608.2h). The player subjects of a
 * {@link PlayersFixedWhenFloatedEffect} that read the resolving entry ("target opponent") are fixed to the players they
 * name then, since the float has no entry to read later; a rule whose subject names nobody then floats nothing. An
 * escape grant to graveyard cards ({@link GrantEscapeToGraveyardCardsEffect}, The Grim Captain's Locker) adds an
 * ability, so it modifies characteristics: the cards it reaches are the matching cards in each player's graveyard as it
 * begins, each in that graveyard stay, and a card put there later, or that leaves and comes back, doesn't gain escape
 * (CR 611.2c, 400.7). "Spells with the chosen name" ({@link SpellsWithChosenNameCantBeCastEffect}) are those with the
 * name this resolution chose; with none chosen, nothing floats.
 */
@Component
@RequiredArgsConstructor
public class GrantStaticEffectToPlayerEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantStaticEffectToPlayerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var grant = (GrantStaticEffectToPlayerEffect) effect;
        UUID sourcePermanentId = null;
        if (grant.duration().isSourceLinked()) {
            // A "for as long as" grant whose source already left never begins (CR 611.2b).
            sourcePermanentId = entry.getSourcePermanentId();
            if (sourcePermanentId == null || gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
                return;
            }
        } else if (namesItsSource(grant.staticEffect())) {
            // "Dealt to this creature instead" floated this turn (Kjeldoran Royal Guard): "this creature" is the
            // ability's source, so the float keeps it; once it has left, the redirection does nothing (CR 614.9).
            sourcePermanentId = entry.getSourcePermanentId();
        }
        CardEffect staticEffect = grant.staticEffect();
        if (staticEffect instanceof AmountsFixedWhenFloatedEffect withAmounts) {
            AmountContext context = AmountContext.forStackEntry(entry, entry.getSourcePermanentId() == null
                    ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
            staticEffect = withAmounts.withAmountsFixed(amount -> amount instanceof Fixed
                    ? amount : new Fixed(amountEvaluationService.evaluate(gameData, amount, context)));
        }
        if (staticEffect instanceof PlayersFixedWhenFloatedEffect withPlayers) {
            boolean[] namesNobody = {false};
            staticEffect = withPlayers.withPlayersFixed(subject -> {
                if (!subject.needsStackEntry()) {
                    return subject;
                }
                List<UUID> fixed = subjectResolutionService.players(gameData, entry, effect, subject);
                namesNobody[0] |= fixed.isEmpty();
                return fixedPlayers(fixed, subject);
            });
            if (namesNobody[0]) {
                return;
            }
        }
        if (staticEffect instanceof SpellsWithChosenNameCantBeCastEffect rule) {
            String chosenName = entry.getChosenCardName();
            if (chosenName == null) {
                return;
            }
            staticEffect = rule.about(chosenName);
        }
        List<String> names = new ArrayList<>();
        for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, grant.player())) {
            names.add(gameData.playerIdToName.get(playerId));
            CardEffect floated = staticEffect instanceof GrantEscapeToGraveyardCardsEffect escape
                    ? snapshotEscapeGrant(gameData, playerId, entry, escape)
                    : staticEffect;
            gameData.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(),
                    FaceDownVisibility.ref(gameData, entry).renderPublic(),
                    sourcePermanentId,
                    entry.getControllerId(),
                    floated,
                    null,
                    playerId,
                    null,
                    grant.duration(),
                    0L));
        }
        if (!names.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    " affects " + String.join(", ", names) + durationText(grant.duration()) + "."));
        }
    }

    /** How long the grant lasts, as the log says it; the grant's durations are the six of {@link GrantStaticEffectToPlayerEffect}. */
    private static String durationText(Duration duration) {
        if (Duration.UNTIL_END_OF_TURN.equals(duration)) {
            return " until end of turn";
        } else if (Duration.UNTIL_END_OF_COMBAT.equals(duration)) {
            return " until end of combat";
        } else if (Duration.UNTIL_YOUR_NEXT_TURN.equals(duration)) {
            return " until their controller's next turn";
        } else if (Duration.UNTIL_PLANESWALK.equals(duration)) {
            return " until a player planeswalks";
        } else if (Duration.PERMANENT.equals(duration)) {
            return " for the rest of the game";
        }
        return " for as long as its source remains";
    }

    /** The escape grant narrowed to the matching cards in {@code playerId}'s graveyard now, each in its current stay. */
    private GrantEscapeToGraveyardCardsEffect snapshotEscapeGrant(GameData gameData, UUID playerId, StackEntry entry,
                                                                  GrantEscapeToGraveyardCardsEffect escape) {
        Map<UUID, Long> versions = new HashMap<>();
        for (Card card : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
            if (predicateEvaluationService.matchesCardPredicate(card, escape.filter(), entry.getCard().getId(), gameData)) {
                versions.put(card.getId(), gameData.graveyardEntryVersion(card.getId()));
            }
        }
        return new GrantEscapeToGraveyardCardsEffect(
                new CardIdSetPredicate(versions.keySet(), versions),
                escape.alternateManaCost(),
                escape.additionalGraveyardExileCount());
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

    /** Whether the granted static effect acts on its own source permanent ("dealt to this creature instead"). */
    private static boolean namesItsSource(CardEffect staticEffect) {
        return staticEffect instanceof RedirectPlayerDamageToSelfEffect redirect
                && redirect.subject() instanceof PermanentSubject.Source;
    }
}
