package com.github.laxika.magicalvibes.service.cast;

/**
 * The generic mana that reductions from every source take off one activated ability's cost, collected before any is
 * applied. Reductions that "can't reduce the mana in that cost to less than one mana" are kept apart: their player
 * applies the reductions in any order (CR 601.2f, 602.2b), and the limited ones first is always the cheapest.
 */
public final class AbilityCostReductions {

    private int leavingOneMana;
    private int unlimited;

    /** Adds a reduction of {@code amount} generic mana, limited to leaving one mana when {@code leavesOneMana}. */
    public void add(int amount, boolean leavesOneMana) {
        if (leavesOneMana) {
            leavingOneMana += amount;
        } else {
            unlimited += amount;
        }
    }

    /**
     * The generic mana these reductions take off a cost whose increases are already added to it.
     *
     * @param genericCost the generic mana in the cost, which is all a reduction can take
     * @param totalCost   all the mana in the cost
     */
    public int amountOff(int genericCost, int totalCost) {
        int limited = Math.min(leavingOneMana, Math.max(0, totalCost - 1));
        return Math.min(limited + unlimited, Math.max(0, genericCost));
    }
}
