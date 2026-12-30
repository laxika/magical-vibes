package com.github.laxika.magicalvibes.model;

import java.util.List;

/**
 * What the game remembers to notice a loop of mandatory actions (CR 104.4b): the stack objects that led to one another
 * since a player last did anything but pass priority.
 *
 * @param turnNumber     the turn the objects resolve in
 * @param step           the step they resolve in
 * @param resolvingDepth the {@link StackEntry#getMandatoryDepth()} of the last one to begin resolving
 * @param resources      what the players had as the first one began resolving, so an ending the loop leads to is told
 *                       from none
 */
public record MandatoryLoopWatch(int turnNumber, TurnStep step, int resolvingDepth, List<Integer> resources) {
}
