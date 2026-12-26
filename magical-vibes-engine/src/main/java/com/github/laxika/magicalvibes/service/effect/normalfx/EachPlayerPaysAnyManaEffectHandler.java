package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerPaysAnyManaEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerPaysAnyManaEffect.Resource;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Asks one amount prompt per payer who could pay anything ({@link PlayersAsked}), resolving again at its own index for
 * each answer, and adds each payment to its step as it is made. A mana prompt lets its player activate mana abilities
 * while it is open; an amount the pool can't cover yet is asked again. Each answer's payment is the first change of the
 * run that answers it, so a life payment's Lich's Duel Mastery question is asked first and the payment made then, with
 * the same amount.
 */
@Component
@RequiredArgsConstructor
public class EachPlayerPaysAnyManaEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private static final ManaCost X_COST = new ManaCost("{X}");

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LifeSupport lifeSupport;
    private final PotentialManaService potentialManaService;
    private final SubjectResolutionService subjectResolutionService;
    private final ResolutionCostPaymentService costPayment;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerPaysAnyManaEffect.class;
    }

    /** Only paying life can kill: a mana or energy payment never asks a death replacement. */
    @Override
    public boolean asksDeathReplacementsFirst(CardEffect effect) {
        return ((EachPlayerPaysAnyManaEffect) effect).resource() == Resource.LIFE;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        EachPlayerPaysAnyManaEffect pay = (EachPlayerPaysAnyManaEffect) effect;
        gameData.rerunCurrentEffectAfterInteraction = false;
        int effectIndex = entry.getResolvingEffectIndex();
        PlayersAsked asked = entry.playersAsked(effectIndex);
        if (asked == null) {
            entry.recordStep(pay.resource().stepKind(), StepOutcome.NONE);
            List<UUID> payers = subjectResolutionService.players(gameData, entry, pay, pay.payers());
            asked = PlayersAsked.asking(effectIndex, SubjectResolutionService.turnOrderFrom(gameData,
                    pay.startingWithYou() ? entry.getControllerId() : gameData.activePlayerId).stream()
                    .filter(payers::contains)
                    .toList());
        } else {
            asked = asked.among(gameData.playerIds);
            // An answer still there is not paid yet: a payment stopped for a death replacement is made now.
            for (PlayersAsked.Number answer : asked.answers(PlayersAsked.Number.class)) {
                asked = paid(gameData, entry, pay, answer) ? asked.carriedOut() : asked.again();
            }
        }
        // A payer who can't pay anything isn't asked.
        for (; asked.current() != null; asked = asked.skipped()) {
            if (maxPotential(gameData, asked.current(), pay.resource()) > 0) {
                entry.setProgress(asked);
                prompt(gameData, asked.current(), entry.getCard().getName(), pay.resource());
                return;
            }
        }
        entry.endProgress(effectIndex);
    }

    /** Pays the answered amount and adds it to the step; {@code false}, and nothing paid, while the pool can't cover it. */
    private boolean paid(GameData gameData, StackEntry entry, EachPlayerPaysAnyManaEffect pay,
                         PlayersAsked.Number answer) {
        UUID playerId = answer.playerId();
        int amount = answer.value();
        String playerName = gameData.playerIdToName.get(playerId);
        String cardName = entry.getCard().getName();
        if (amount < 0 || amount > payableNow(gameData, playerId, pay.resource())) {
            if (pay.resource().isMana()) {
                gameLogService.append(gameData, GameLog.text(playerName + " can't pay {" + amount + "} for "
                        + cardName + " (tap mana sources, then choose again)."));
            }
            return false;
        }
        if (amount > 0) {
            // The payment itself records its mana as the step, in the place of the earlier players'.
            StepOutcome before = entry.getResolutionResults().outcome(pay.resource().stepKind());
            payNow(gameData, playerId, entry.getControllerId(), amount, pay.resource(), cardName);
            entry.recordStep(pay.resource().stepKind(), before.plus(StepOutcome.ofAmounts(Map.of(playerId, amount))));
        }
        gameLogService.append(gameData, GameLog.text(playerName + paidText(amount, pay.resource()) + cardName + "."));
        return true;
    }

    private void prompt(GameData gameData, UUID playerId, String cardName, Resource resource) {
        int max = maxPotential(gameData, playerId, resource);
        String prompt = resource == Resource.X_MANA ? "Choose X to pay {X} for " + cardName + "."
                : "Pay any amount of " + resourceName(resource) + " for " + cardName + ".";
        interactionHandlerRegistry.begin(gameData, resource == Resource.LIFE
                ? PendingInteraction.XValueChoice.lifePayment(playerId, max, prompt, cardName)
                : new PendingInteraction.XValueChoice(playerId, max, prompt, cardName, resource.isMana()));
    }

    /**
     * The most the player could pay: for mana, the pool plus what untapped sources could add, since mana abilities
     * may be activated during the payment (CR 605.3a).
     */
    private int maxPotential(GameData gameData, UUID playerId, Resource resource) {
        if (!resource.isMana()) {
            return payableNow(gameData, playerId, resource);
        }
        ManaPool potential = potentialManaService.buildManaWindowPoolForSpecialAction(gameData, playerId);
        if (resource == Resource.X_MANA) {
            new ManaRestriction.XCosts().applyTo(potential, ManaColor.COLORLESS,
                    potentialManaService.potentialXCostOnlyMana(gameData, playerId));
        }
        return payableFrom(potential, resource);
    }

    /** What the player can pay in full right now (CR 118.3): the pool, their energy, their life (CR 119.4). */
    private int payableNow(GameData gameData, UUID playerId, Resource resource) {
        return switch (resource) {
            case MANA, X_MANA -> {
                ManaPool pool = gameData.playerManaPools.get(playerId);
                yield pool == null ? 0 : payableFrom(pool, resource);
            }
            case ENERGY -> gameData.playerEnergyCounters.getOrDefault(playerId, 0);
            case LIFE -> gameQueryService.canPlayerLoseLife(gameData, playerId)
                    ? Math.max(0, gameData.getLife(playerId)) : 0;
        };
    }

    /**
     * The largest amount of mana {@code pool} pays as a resolution-time cost: not a spell, so Powerstone mana pays it;
     * {@code X_MANA} is a cost with {X}, so X-only mana pays it too.
     */
    private static int payableFrom(ManaPool pool, Resource resource) {
        if (resource == Resource.X_MANA) {
            return X_COST.calculateMaxXForResolutionCost(pool);
        }
        int low = 0;
        int high = Math.max(0, pool.getTotalAllMana());
        while (low < high) {
            int candidate = low + (high - low + 1) / 2;
            if (new ManaCost("{" + candidate + "}").canPayResolutionCost(pool)) {
                low = candidate;
            } else {
                high = candidate - 1;
            }
        }
        return low;
    }

    /**
     * Pays {@code amount}. Mana an opponent of the effect's controller pays (a join forces contribution, Mana-Charged
     * Dragon) is a tax paid to that controller for Tax Taker, as Reflect's optional payment is; the controller's own
     * payment is none.
     */
    private void payNow(GameData gameData, UUID playerId, UUID controllerId, int amount, Resource resource,
                        String cardName) {
        switch (resource) {
            case MANA -> costPayment.payManaFromPool(gameData, playerId, new ManaCost("{" + amount + "}"), controllerId);
            case X_MANA -> costPayment.payManaFromPool(gameData, playerId, X_COST, amount, controllerId);
            case ENERGY -> gameData.removePlayerEnergyCounters(playerId, amount);
            case LIFE -> lifeSupport.applyLifePayment(gameData, playerId, amount, cardName);
        }
    }

    private static String paidText(int amount, Resource resource) {
        if (amount == 0) {
            return " pays no " + resourceName(resource) + " for ";
        }
        return switch (resource) {
            case MANA, X_MANA -> " pays {" + amount + "} for ";
            case ENERGY -> " pays " + amount + " energy for ";
            case LIFE -> " pays " + amount + " life for ";
        };
    }

    private static String resourceName(Resource resource) {
        return switch (resource) {
            case MANA, X_MANA -> "mana";
            case ENERGY -> "energy";
            case LIFE -> "life";
        };
    }
}
