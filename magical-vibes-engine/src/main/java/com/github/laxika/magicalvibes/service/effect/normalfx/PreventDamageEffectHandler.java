package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ForPreventedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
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
    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final DamageSourceFilters damageSourceFilters;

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
            Permanent source = entry.getSourcePermanentId() == null ? entry.getSourcePermanentSnapshot()
                    : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            int amount = amountEvaluationService.evaluate(gameData, next.amount(),
                    AmountContext.forStackEntry(entry, source));
            if (amount <= 0) {
                return;
            }
            prevention = prevention.preventing(new PreventedAmount.Next(new Fixed(amount), next.inTotal()));
        }
        if (prevention.rider() != null) {
            List<UUID> targets = entry.targetsForEffect(effect);
            prevention = prevention.andThen(prevention.rider().inForceAs(entry.getCard(),
                    targets.isEmpty() ? entry.getTargetId() : targets.getFirst()));
        }
        if (prevention.duration() == Duration.WHILE_SOURCE_REMAINS
                && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) == null) {
            return;
        }
        for (DamageMatch named : withSourcesNamed(gameData, entry, effect, damage)) {
            putInForce(gameData, entry, effect, prevention, named);
        }
    }

    /**
     * {@code damage} with its sources as the spell or ability names them now, one for each object whose damage it
     * prevents; none when it names no source.
     */
    private List<DamageMatch> withSourcesNamed(GameData gameData, StackEntry entry, CardEffect effect,
                                               DamageMatch damage) {
        if (damage.sources() != null) {
            PermanentPredicate sources = damageSourceFilters.fixed(gameData, entry, damage.sources());
            if (sources == null) {
                return List.of();
            }
            damage = damage.from(sources);
        }
        if (damage.sourceControllers() != null && !isJudgedLater(damage.sourceControllers())) {
            UUID controllerId = subjectResolutionService.player(gameData, entry, effect, damage.sourceControllers());
            if (controllerId == null) {
                return List.of();
            }
            damage = damage.fromSourcesControlledBy(Subjects.player(controllerId));
        }
        if (damage.dealers() == null) {
            return List.of(damage);
        }
        PermanentPredicate rule = switch (damage.dealers()) {
            case PermanentSubject.ControlledBy set -> subjectResolutionService.lastingRule(gameData, entry, effect, set);
            case PermanentSubject.Except except -> subjectResolutionService.lastingRule(gameData, entry, effect, except);
            default -> null;
        };
        if (rule != null) {
            return List.of(damage.withDealersNamed(rule));
        }
        List<DamageMatch> named = new ArrayList<>();
        for (UUID dealerId : dealerIds(gameData, entry, effect, damage.dealers())) {
            named.add(damage.withDealerNamed(dealerId));
            // A later "source of your choice" may be this one even once it is gone (CR 609.7a).
            Card dealer = damageSourceChoiceSupport.sourceCard(gameData, dealerId);
            if (dealer != null) {
                gameData.addWaitingDamageSource(dealerId, dealer);
            }
        }
        return named;
    }

    private List<UUID> dealerIds(GameData gameData, StackEntry entry, CardEffect effect, PermanentSubject dealers) {
        return switch (dealers) {
            case PermanentSubject.Source ignored -> entry.getSourcePermanentId() == null ? List.of()
                    : List.of(entry.getSourcePermanentId());
            case PermanentSubject.Granter granter when granter.boundPermanentId() != null ->
                    List.of(granter.boundPermanentId());
            default -> subjectResolutionService.damageSourceIds(gameData, entry, effect, dealers);
        };
    }

    /**
     * Puts {@code damage}'s prevention in force: one effect for each recipient named now, one for a set and the players.
     * "The next N damage" is a shield for each recipient there is now (CR 615.7, 615.11), unless it is N in total.
     */
    private void putInForce(GameData gameData, StackEntry entry, CardEffect effect,
                            PreventDamageEffect prevention, DamageMatch damage) {
        PermanentSubject permanents = damage.permanents();
        PlayerSubject players = damage.players();
        boolean next = prevention.amount() instanceof PreventedAmount.Next shield && !shield.inTotal();
        if (permanents != null && (next || prevention.recipientsLockedIn() || !permanents.isSet())) {
            for (Permanent recipient : subjectResolutionService.permanents(gameData, entry, effect, permanents)) {
                protect(gameData, entry, prevention.inForceAs(damage.withRecipients(Subjects.named(recipient.getId()), null)),
                        recipient);
            }
            permanents = null;
        }
        if (players != null && (next || !isJudgedLater(players))) {
            for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, players)) {
                PreventDamageEffect inForce = prevention.inForceAs(damage.withRecipients(null, Subjects.player(playerId)));
                if (next) {
                    addShield(gameData, entry, waitsForEndStep(inForce) ? inForce.andThen((PreventionRider) null) : inForce);
                    gameLogService.append(gameData, GameLog.text("The next " + inForce.left() + " " + kind(inForce)
                            + "that would be dealt to " + gameData.playerIdToName.get(playerId)
                            + " is prevented " + until(inForce)));
                } else {
                    addPrevention(gameData, entry, inForce);
                }
            }
            players = null;
        }
        if (permanents != null || players != null) {
            addPrevention(gameData, entry, prevention.inForceAs(damage.withRecipients(permanents, players)));
        }
    }

    /** Puts {@code inForce}, which names {@code recipient}, in force on it. */
    private void protect(GameData gameData, StackEntry entry, PreventDamageEffect inForce, Permanent recipient) {
        PreventionRider rider = inForce.rider();
        boolean later = waitsForEndStep(inForce);
        if (later && !gameQueryService.isCreature(gameData, recipient)) {
            inForce = inForce.andThen((PreventionRider) null);
            later = false;
        }
        FloatingContinuousEffect prevention = gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(
                entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId(), inForce,
                recipient.getId(), inForce.duration()));
        if (later) {
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                    Triggers.endStep(ActivePlayer.ANY), entry.getControllerId(), entry.getCard(),
                    entry.getSourcePermanentId(), recipient.getId(),
                    new ForPreventedDamageEffect(prevention.id(), rider.effects())));
        }
        String what = inForce.amount() instanceof PreventedAmount.Next ? "The next " + inForce.left() + " " : "All ";
        GameLog.Builder line = GameLog.builder().text(what + kind(inForce) + "that would be dealt to ")
                .ref(FaceDownVisibility.ref(gameData, recipient));
        GameText.ObjectRef dealer = dealer(gameData, inForce);
        if (dealer != null) {
            line.text(" by ").ref(dealer);
        }
        gameLogService.append(gameData, line.text(" is prevented " + until(inForce)).build());
    }

    /** Whether what it does for the damage waits for the next end step, which is only about a creature. */
    private static boolean waitsForEndStep(PreventDamageEffect prevention) {
        return prevention.rider() != null && prevention.rider().timing() == PreventionRider.Timing.NEXT_END_STEP;
    }

    private void addPrevention(GameData gameData, StackEntry entry, PreventDamageEffect prevention) {
        addShield(gameData, entry, prevention);
        String once = prevention.amount() instanceof PreventedAmount.NextTime ? "once " : "";
        GameText.ObjectRef dealer = dealer(gameData, prevention);
        gameLogService.append(gameData, dealer == null
                ? GameLog.cardThen(entry.getCard(), " will prevent " + kind(prevention) + once + until(prevention))
                : GameLog.builder().card(entry.getCard()).text(" will prevent " + kind(prevention) + "from ").ref(dealer)
                        .text(" " + once + until(prevention)).build());
    }

    /** The one object whose damage {@code prevention} prevents, or {@code null}. */
    private GameText.ObjectRef dealer(GameData gameData, PreventDamageEffect prevention) {
        UUID dealerId = prevention.damage().sourceId();
        if (dealerId == null) {
            return null;
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, dealerId);
        if (permanent != null) {
            return FaceDownVisibility.ref(gameData, permanent);
        }
        Card card = damageSourceChoiceSupport.sourceCard(gameData, dealerId);
        return card == null ? null : GameText.ObjectRef.visible(card);
    }

    private static void addShield(GameData gameData, StackEntry entry, PreventDamageEffect prevention) {
        gameData.addShield(entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId(), null,
                prevention, prevention.duration());
    }

    /** Whether {@code players} is judged as the damage would be dealt, not named as the spell or ability resolves. */
    private static boolean isJudgedLater(PlayerSubject players) {
        return players instanceof PlayerSubject.You || players instanceof PlayerSubject.Each;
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
