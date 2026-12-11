package com.github.laxika.magicalvibes.model.effect;

/**
 * "As this enters, choose a player / an opponent / two players" (CR 614.1c): the controller chooses before the permanent
 * is on the battlefield, and the permanent keeps the chosen players ({@code Permanent.getChosenPlayerIds()}) for its
 * abilities. A choice with only as many candidates as players to choose is made unasked.
 *
 * @param playerCount   how many different players are chosen
 * @param opponentsOnly whether only the controller's opponents can be chosen
 * @param secret        whether the choice is made secretly ("secretly choose an opponent"): it is not announced, and only
 *                      the player who made it can reveal it
 */
public record ChoosePlayerOnEnterEffect(int playerCount, boolean opponentsOnly, boolean secret)
        implements ReplacementEffect {

    public ChoosePlayerOnEnterEffect {
        if (playerCount < 1) {
            throw new IllegalArgumentException("playerCount must be positive");
        }
    }

    /** "As this enters, choose a player." */
    public static ChoosePlayerOnEnterEffect player() {
        return new ChoosePlayerOnEnterEffect(1, false, false);
    }

    /** "As this enters, choose {@code count} players." */
    public static ChoosePlayerOnEnterEffect players(int count) {
        return new ChoosePlayerOnEnterEffect(count, false, false);
    }

    /** "As this enters, choose an opponent." */
    public static ChoosePlayerOnEnterEffect opponent() {
        return new ChoosePlayerOnEnterEffect(1, true, false);
    }

    /** "As this enters, secretly choose an opponent." */
    public static ChoosePlayerOnEnterEffect secretOpponent() {
        return new ChoosePlayerOnEnterEffect(1, true, true);
    }
}
