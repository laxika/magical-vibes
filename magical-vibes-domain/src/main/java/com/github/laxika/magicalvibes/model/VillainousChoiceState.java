package com.github.laxika.magicalvibes.model;

/** Progress state for a sequential villainous choice. */
@InCopies(InCopies.Treatment.COPIED)
public class VillainousChoiceState implements ChosenModeHolder {

    public boolean active;
    /** Number of additional repetitions still owed by a villainous-choice replacement. */
    public int additionalChoicesRemaining = -1;
    public String chosenMode;
    public boolean waitingForDiscard;
    public boolean waitingForControllerMay;
    public boolean waitingForCardChoice;

    public void reset() {
        active = false;
        additionalChoicesRemaining = -1;
        chosenMode = null;
        waitingForDiscard = false;
        waitingForControllerMay = false;
        waitingForCardChoice = false;
    }

    @Override
    public void recordChosenMode(String mode) {
        chosenMode = mode;
    }
}
