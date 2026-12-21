package com.github.laxika.magicalvibes.model;

/**
 * The progress state of a resolution that pauses for a player to pick one of several labelled options (pay or don't,
 * sacrifice, discard or lose life) and, when resumed, carries out the option recorded here.
 */
public interface ChosenModeHolder {

    /** Records {@code mode}, the label of the option the player picked, for the resumed resolution to carry out. */
    void recordChosenMode(String mode);
}
