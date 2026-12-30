package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Pays the mana a special action costs (CR 116.2), its Phyrexian symbols with life where the pool can't pay them. */
@Component
@RequiredArgsConstructor
public class SpecialActionPayments {

    private final ManaSpendRules manaSpendRules;
    private final LifeSupport lifeSupport;

    /**
     * {@code playerId}'s payment from {@code pool} for the special action {@code action}, so restricted mana is judged
     * against what the action is.
     */
    public ManaSpendContext context(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor.SpecialAction action) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, action);
    }

    /** How many separate life payments {@link #pay} would make for {@code cost}: one for its Phyrexian mana, or none. */
    public static int lifePayments(ManaCost cost, ManaPool pool, ManaSpendContext context, int xValue) {
        return cost.hasPhyrexianMana() && cost.payPhyrexianManaAuto(pool.copy(), context, xValue) > 0 ? 1 : 0;
    }

    /**
     * Pays {@code cost}, whose Phyrexian symbols have already been selected by a cost replacement, for the payment
     * {@code context} describes.
     */
    public void pay(GameData gameData, UUID playerId, ManaCost cost, ManaPool pool, ManaSpendContext context,
                    int xValue) {
        int phyrexianLifeCost = cost.hasPhyrexianMana()
                ? cost.payPhyrexianManaAuto(pool, context, xValue) : 0;
        cost.pay(pool, context, xValue);
        if (phyrexianLifeCost > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, phyrexianLifeCost, "Phyrexian mana");
        }
    }
}
