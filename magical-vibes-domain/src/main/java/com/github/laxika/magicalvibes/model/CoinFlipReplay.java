package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * The coin flips of the resolving effect, or of a player's answer being completed, that a choice may stop: which result
 * of a Krark's Thumb flip to keep, or whether Pokey, the Scallywagg rolls a d20 instead. Once it is made the effect is
 * resolved, or the answer completed, again and reads these flips back instead of flipping anew.
 */
@InCopies(InCopies.Treatment.COPIED)
public class CoinFlipReplay {

    /** The flips made since the run began or since its last checkpoint, in order. */
    private final List<RecordedCoinFlip> flips = new ArrayList<>();
    /** How many of {@link #flips} the current run has read back so far. */
    private int readBack;
    /**
     * Whether the run has changed nothing since it began or since its last checkpoint, so a flip can stop it. Each
     * coin-flip call consumes it; a checkpoint reopens it.
     */
    private boolean canStop;
    /**
     * The resolving effect whose handler resumes at checkpoints, or {@code null}. Only its own checkpoints count: an
     * effect it dispatches sees a different value.
     */
    private CardEffect checkpointEffect;
    /** Where {@link #checkpointEffect} resumes when it is resolved again. */
    private int resumePoint;
    /** The answer to Pokey's "you may instead roll a d20", until the flip it is about reads it. */
    private Boolean pokeyAnswer;
    /** The answer to complete again once every result is chosen, or {@code null} when none was stopped. */
    private GameData.CoinFlipChoiceReplay stoppedAnswer;

    /**
     * An effect or answer runs, which a flip can stop when {@code canStop}; {@code checkpointEffect} is the effect when
     * its handler resumes at checkpoints, else {@code null}.
     */
    public void begin(boolean canStop, CardEffect checkpointEffect) {
        this.canStop = canStop;
        this.checkpointEffect = checkpointEffect;
        if (canStop) {
            readBack = 0;
        }
    }

    /** The run is over: unless a flip {@code stopped} it, its flips won't be read back. */
    public void end(boolean stopped) {
        closeWindow();
        checkpointEffect = null;
        if (!stopped) {
            forgetFlips();
            resumePoint = 0;
        }
    }

    /** Nothing that happens from now on can be stopped by a flip and run again. */
    public void closeWindow() {
        canStop = false;
    }

    /** {@link #closeWindow}, and whether a flip could have stopped the run until now. */
    public boolean takeWindow() {
        boolean open = canStop;
        canStop = false;
        return open;
    }

    /** What {@code effect} did so far is done: if a later flip stops it, it resumes from {@code resumePoint}. */
    public void checkpoint(CardEffect effect, int resumePoint) {
        if (effect == null || checkpointEffect != effect) {
            return;
        }
        forgetFlips();
        this.resumePoint = resumePoint;
        canStop = true;
    }

    /** Where {@code effect} resumes: its last checkpoint's point, or 0. */
    public int resumePointOf(CardEffect effect) {
        return effect != null && checkpointEffect == effect ? resumePoint : 0;
    }

    private void forgetFlips() {
        flips.clear();
        readBack = 0;
    }

    /** Whether the current run hasn't read back every recorded flip yet. */
    public boolean hasFlipsToReadBack() {
        return readBack < flips.size();
    }

    /** Whether the run is made again and has read back none or only some of its flips, so nothing is new in it yet. */
    public boolean isReadingBack() {
        return canStop && hasFlipsToReadBack();
    }

    /** Records {@code made}, new flips of the current run. */
    public void record(List<RecordedCoinFlip> made) {
        flips.addAll(made);
        readBack += made.size();
    }

    /** Reads back the next {@code count} recorded flips, or those left. */
    public List<RecordedCoinFlip> readBack(int count) {
        int from = readBack;
        readBack = Math.min(from + count, flips.size());
        return List.copyOf(flips.subList(from, readBack));
    }

    /** The recorded flips, in order. */
    public List<RecordedCoinFlip> flips() {
        return List.copyOf(flips);
    }

    /** Whether the kept result of the flip at {@code index} is still to be chosen. */
    public boolean awaitsChoice(int index) {
        return index >= 0 && index < flips.size() && flips.get(index).awaitsChoice();
    }

    /** The flip at {@code index} keeps heads, or tails. */
    public void keep(int index, boolean heads) {
        if (!flips.get(index).awaitsChoice()) {
            throw new IllegalStateException("That coin flip's result was already chosen");
        }
        flips.set(index, flips.get(index).withHeads(heads));
    }

    /** Whether Pokey {@code replaces} the flip that asked. */
    public void answerPokey(boolean replaces) {
        pokeyAnswer = replaces;
    }

    /** The answer about Pokey for the flip that asked, which is then forgotten; {@code null} when it wasn't asked. */
    public Boolean takePokeyAnswer() {
        Boolean answer = pokeyAnswer;
        pokeyAnswer = null;
        return answer;
    }

    /** {@code answer} was stopped by a flip and is to be completed again. */
    public void stoppedAnswer(GameData.CoinFlipChoiceReplay answer) {
        stoppedAnswer = answer;
    }

    /** The stopped answer, which is then forgotten; {@code null} when none was stopped. */
    public GameData.CoinFlipChoiceReplay takeStoppedAnswer() {
        GameData.CoinFlipChoiceReplay answer = stoppedAnswer;
        stoppedAnswer = null;
        return answer;
    }
}
