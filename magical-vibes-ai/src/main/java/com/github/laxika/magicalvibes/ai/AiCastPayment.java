package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * How an AI answers the mana questions of its own cast that the cast session asks: its payment step
 * ({@link CastStep#PAYMENT}) and how many Phyrexian mana symbols it pays with life ({@link CastStep#PHYREXIAN}). The
 * live AI and the MCTS simulator share it and differ only in how a mana source is tapped: the live AI through its game
 * actions, the simulator on the simulated game itself, each passed as an {@link AiManaManager.ManaTapAction}, and in
 * whether a source whose mana ability asks a question (a color to add) may be tapped: the simulator answers such a
 * question by policy, the live AI's payment does not stop for one.
 */
public final class AiCastPayment {

    private final AiManaManager manaManager;
    private final boolean skipChoiceSources;

    /**
     * @param skipChoiceSources whether a mana source whose ability would ask a question when tapped is left untapped
     */
    public AiCastPayment(AiManaManager manaManager, boolean skipChoiceSources) {
        this.manaManager = manaManager;
        this.skipChoiceSources = skipChoiceSources;
    }

    /**
     * The key {@code playerId} answers the payment step {@code choice} asks with (CR 601.2g, 601.2h):
     * {@link CastAnnouncer#PAY} once its mana sources are tapped for the cast's total cost and its pool covers it,
     * else {@link CastAnnouncer#DONT_PAY}. A cast that must be made if able offers no "Don't cast it", so it is paid
     * whatever was tapped. {@code worthIt} is asked only of a cast that may be declined, before anything is tapped:
     * a cast not worth its mana is not paid.
     */
    public String answerPayment(GameData gameData, UUID playerId, PendingInteraction.ColorChoice choice,
                                BooleanSupplier worthIt, AiManaManager.ManaTapAction tap) {
        ChoiceContext.CastStepChoice step = (ChoiceContext.CastStepChoice) choice.context();
        boolean mustPay = !choice.keys().contains(CastAnnouncer.DONT_PAY);
        boolean pay = (mustPay || worthIt.getAsBoolean())
                && floatManaForCastPayment(gameData, playerId, step, mustPay, tap) || mustPay;
        return pay ? CastAnnouncer.PAY : CastAnnouncer.DONT_PAY;
    }

    /**
     * Taps {@code playerId}'s mana sources for the total cost of the cast {@code step} asks to pay (CR 601.2f,
     * 601.2g), as the engine's payment found it ({@link ManaDue}). Returns whether their mana pool then covers that
     * cost. A cost the pool already covers is one the engine still found short, so every source is tapped when the cast
     * must be made, and else it isn't paid; nor is one no mana can pay.
     */
    public boolean floatManaForCastPayment(GameData gameData, UUID playerId, ChoiceContext.CastStepChoice step,
                                           boolean mustPay, AiManaManager.ManaTapAction tap) {
        ManaDue due = step.manaDue();
        if (due == null) {
            return false;
        }
        if (covers(gameData, playerId, due)) {
            if (!mustPay) {
                return false;
            }
            manaManager.tapSourcesFor(gameData, playerId, due,
                    manaManager.buildVirtualManaPool(gameData, playerId).getTotal(), tap, skipChoiceSources);
            return true;
        }
        manaManager.tapSourcesFor(gameData, playerId, due, 0, tap, skipChoiceSources);
        return covers(gameData, playerId, due);
    }

    private boolean covers(GameData gameData, UUID playerId, ManaDue due) {
        return new ManaCost(due.manaCost()).canPay(gameData.playerManaPools.get(playerId),
                manaManager.contextFor(gameData, playerId, due.paidFor()).withPermissions(due.permissions()), 0,
                due.additionalGeneric());
    }

    /**
     * How many Phyrexian mana symbols {@code playerId} pays with 2 life each at the Phyrexian step {@code choice} asks
     * (CR 107.4f, 601.2b): as many as their mana sources couldn't pay beside the rest of the spell's mana cost and X,
     * as an automatic payment would, within what the step allows.
     */
    public int phyrexianLifeSymbols(GameData gameData, UUID playerId, PendingInteraction.XValueChoice choice) {
        Card face = choice.castStep().face();
        ManaCost cost = face == null ? null : gameData.manaCostOf(face);
        int lifePaid = 0;
        if (cost != null) {
            ManaPool potential = new ManaPool(manaManager.buildVirtualManaPool(gameData, playerId));
            lifePaid = cost.payPhyrexianManaAuto(potential,
                    manaManager.contextFor(gameData, playerId, potential, new ManaPaidFor.Spell(face)),
                    choice.castStep().cast().request().xValue());
        }
        return Math.max(choice.minValue(), Math.min(choice.maxValue(), lifePaid / 2));
    }
}
