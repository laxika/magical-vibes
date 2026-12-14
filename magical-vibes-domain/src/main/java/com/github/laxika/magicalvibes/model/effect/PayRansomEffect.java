package com.github.laxika.magicalvibes.model.effect;

/**
 * "Pay the ransom": a special action that ends the control effect, and this granted ability, that the permanent which
 * granted the ability ({@code StackEntry.getGrantingPermanentId()}) has over the permanent the ability is on.
 */
public record PayRansomEffect() implements CardEffect {

    @Override
    public boolean isSpecialAction() {
        return true;
    }
}
