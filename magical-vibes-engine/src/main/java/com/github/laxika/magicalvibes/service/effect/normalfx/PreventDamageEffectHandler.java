package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.DamagePreventionLifeGainShield;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Puts a spell's or ability's {@link PreventDamageEffect} in force as floating effects (CR 611.2a). What it names as it
 * resolves (a target, "this creature", a chosen color) is written into them; a set ("creatures you control") stays a
 * set, judged as each damage would be dealt (CR 611.2c).
 */
@Component
@RequiredArgsConstructor
public class PreventDamageEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PreventDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var prevention = (PreventDamageEffect) effect;
        DamageMatch damage = prevention.damage();
        if (damage.sourceOfChosenColor()) {
            if (gameData.chosenSpellColor == null) {
                gameData.rerunCurrentEffectAfterInteraction = true;
                playerInputService.beginSpellColorChoice(gameData, entry.getControllerId());
                return;
            }
            damage = damage.withChosenColor(gameData.chosenSpellColor);
            gameData.chosenSpellColor = null;
            gameData.rerunCurrentEffectAfterInteraction = false;
        }
        if (prevention.amount() instanceof PreventedAmount.Next next) {
            preventNext(gameData, entry, prevention, amountEvaluationService.evaluate(gameData, next.amount(),
                    AmountContext.forStackEntry(entry, null)));
            return;
        }
        if (prevention.duration() == Duration.WHILE_SOURCE_REMAINS
                && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) == null) {
            return;
        }
        for (DamageMatch named : withSourcesNamed(gameData, entry, prevention, damage)) {
            putInForce(gameData, entry, prevention, named);
        }
    }

    /**
     * {@code damage} with its sources as the spell or ability names them now, one for each permanent whose damage it
     * prevents; none when it names no source.
     */
    private List<DamageMatch> withSourcesNamed(GameData gameData, StackEntry entry, PreventDamageEffect prevention,
                                               DamageMatch damage) {
        if (damage.sources() != null) {
            PermanentPredicate sources = withChosenSubtype(damage.sources(), chosenSubtype(gameData, entry));
            if (sources == null) {
                return List.of();
            }
            damage = damage.from(sources);
        }
        if (damage.sourceControllers() != null && !isJudgedLater(damage.sourceControllers())) {
            UUID controllerId = subjectResolutionService.player(gameData, entry, prevention, damage.sourceControllers());
            if (controllerId == null) {
                return List.of();
            }
            damage = damage.fromSourcesControlledBy(Subjects.player(controllerId));
        }
        if (damage.dealers() == null) {
            return List.of(damage);
        }
        PermanentPredicate rule = switch (damage.dealers()) {
            case PermanentSubject.ControlledBy set ->
                    subjectResolutionService.lastingRule(gameData, entry, prevention, set);
            case PermanentSubject.Except except ->
                    subjectResolutionService.lastingRule(gameData, entry, prevention, except);
            default -> null;
        };
        if (rule != null) {
            return List.of(damage.withDealersNamed(rule));
        }
        List<DamageMatch> named = new ArrayList<>();
        for (UUID dealerId : idsOf(subjectResolutionService.permanents(gameData, entry, prevention, damage.dealers()))) {
            named.add(damage.withDealersNamed(new PermanentIsSpecificPermanentPredicate(dealerId)));
        }
        return named;
    }

    /** Puts {@code damage}'s prevention in force: one effect for each recipient named now, one for a set and the players. */
    private void putInForce(GameData gameData, StackEntry entry, PreventDamageEffect prevention, DamageMatch damage) {
        PermanentSubject permanents = damage.permanents();
        PlayerSubject players = damage.players();
        if (permanents != null && (prevention.recipientsLockedIn() || !permanents.isSet())) {
            for (Permanent recipient : subjectResolutionService.permanents(gameData, entry, prevention, permanents)) {
                gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(entry.getCard().getName(),
                        entry.getSourcePermanentId(), entry.getControllerId(),
                        prevention.inForceAs(damage.withRecipients(Subjects.named(recipient.getId()), null)),
                        recipient.getId(), prevention.duration()));
                gameLogService.append(gameData, GameLog.textCardText("All " + kind(prevention)
                        + "that would be dealt to ", recipient.getCard(), " is prevented " + until(prevention)));
            }
            permanents = null;
        }
        if (players != null && !isJudgedLater(players)) {
            for (UUID playerId : subjectResolutionService.players(gameData, entry, prevention, players)) {
                addPrevention(gameData, entry, prevention, damage.withRecipients(null, Subjects.player(playerId)));
            }
            players = null;
        }
        if (permanents != null || players != null) {
            addPrevention(gameData, entry, prevention, damage.withRecipients(permanents, players));
        }
    }

    private void addPrevention(GameData gameData, StackEntry entry, PreventDamageEffect prevention, DamageMatch damage) {
        gameData.addShield(entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId(), null,
                prevention.inForceAs(damage), prevention.duration());
        String once = prevention.amount() instanceof PreventedAmount.NextTime ? "once " : "";
        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                " will prevent " + kind(prevention) + once + until(prevention)));
    }

    /**
     * "Prevent the next {@code amount} damage", a shield for each recipient there is now (CR 615.7). Of an ability with
     * several targets it is the first one's (Soldevi Heretic).
     */
    private void preventNext(GameData gameData, StackEntry entry, PreventDamageEffect prevention, int amount) {
        List<UUID> permanents = prevention.damage().permanents() == null ? List.of()
                : idsOf(subjectResolutionService.permanents(gameData, entry, prevention, prevention.damage().permanents()));
        List<UUID> players = prevention.damage().players() == null ? List.of()
                : subjectResolutionService.players(gameData, entry, prevention, prevention.damage().players());
        boolean gainLife = prevention.rider() == PreventionRider.YOU_GAIN_LIFE;
        boolean combatOnly = prevention.damage().damage() == DamageMatch.DamageKind.COMBAT;
        for (UUID permanentId : permanents) {
            if (gainLife) {
                gameData.addShield(new DamagePreventionLifeGainShield(permanentId, entry.getControllerId(), amount));
            } else {
                gameData.addPermanentDamagePreventionShield(entry.getCard().getName(), entry.getSourcePermanentId(),
                        entry.getControllerId(), permanentId, amount, false);
            }
            gameLogService.append(gameData, GameLog.textCardText("The next " + amount
                            + " damage that would be dealt to ",
                    gameQueryService.findPermanentById(gameData, permanentId).getCard(), " this turn is prevented."));
        }
        for (UUID playerId : players) {
            if (gainLife) {
                gameData.addShield(new DamagePreventionLifeGainShield(playerId, entry.getControllerId(), amount));
            } else {
                gameData.addPlayerDamagePreventionShield(entry.getCard().getName(), entry.getControllerId(), playerId,
                        amount, combatOnly);
            }
            gameLogService.append(gameData, GameLog.text("The next " + amount + (combatOnly ? " combat" : "")
                    + " damage that would be dealt to " + gameData.playerIdToName.get(playerId)
                    + " this turn is prevented."));
        }
    }

    /** Whether {@code players} is judged as the damage would be dealt, not named as the spell or ability resolves. */
    private static boolean isJudgedLater(PlayerSubject players) {
        return players instanceof PlayerSubject.You || players instanceof PlayerSubject.Each;
    }

    private static List<UUID> idsOf(List<Permanent> permanents) {
        return permanents.stream().map(Permanent::getId).toList();
    }

    private CardSubtype chosenSubtype(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentSnapshot() != null ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source == null ? null : source.choicesFor(entry.getGainLink()).subtype();
    }

    /** {@code filter} with "of the chosen type" as the type chosen; {@code null} when it needs one and none was. */
    private static PermanentPredicate withChosenSubtype(PermanentPredicate filter, CardSubtype chosenSubtype) {
        if (filter instanceof PermanentHasSourceChosenSubtypePredicate) {
            return chosenSubtype == null ? null : new PermanentHasSubtypePredicate(chosenSubtype);
        }
        if (filter instanceof PermanentAllOfPredicate all) {
            List<PermanentPredicate> parts = new ArrayList<>();
            for (PermanentPredicate part : all.predicates()) {
                PermanentPredicate bound = withChosenSubtype(part, chosenSubtype);
                if (bound == null) {
                    return null;
                }
                parts.add(bound);
            }
            return new PermanentAllOfPredicate(parts);
        }
        return filter;
    }

    private static String kind(PreventDamageEffect prevention) {
        return switch (prevention.damage().damage()) {
            case ALL -> "damage ";
            case COMBAT -> "combat damage ";
            case NONCOMBAT -> "noncombat damage ";
        };
    }

    private static String until(PreventDamageEffect prevention) {
        return prevention.duration() == Duration.UNTIL_END_OF_TURN ? "this turn."
                : prevention.duration() == Duration.WHILE_SOURCE_REMAINS ? "while its source remains." : "for now.";
    }
}
