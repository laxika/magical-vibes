package com.github.laxika.magicalvibes.ai;

import java.util.regex.Pattern;

/**
 * Names the threads of one fuzz game, so that a log line can be traced to the game it belongs to while others run in
 * the same JVM. A game runs on the thread that polls it and on the two executors of its AI players.
 */
record FuzzGameThreads(int gameNumber) {

    private static final Pattern ANY_GAME = Pattern.compile("(ai-)?fuzz-\\d+(-\\d+)?");

    String pollingThread() {
        return "fuzz-" + gameNumber;
    }

    /** The id for the {@link AiDecisionScheduler} of the given player, which prefixes its thread's name with "ai-". */
    String schedulerId(int playerNumber) {
        return pollingThread() + "-" + playerNumber;
    }

    /**
     * Whether a line logged on the named thread concerns this game. A thread that belongs to no game concerns all of
     * them: a failure there must not go unnoticed.
     */
    boolean concerns(String threadName) {
        return threadName.equals(pollingThread())
                || threadName.startsWith("ai-" + pollingThread() + "-")
                || !ANY_GAME.matcher(threadName).matches();
    }
}
