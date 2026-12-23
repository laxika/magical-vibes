package com.github.laxika.magicalvibes.model.replacement;

/**
 * Damage a prevention effect prevents out of what several sources would deal at the same time, while the affected
 * player still chooses whose damage it is (CR 615.7).
 *
 * @param amount      how much of the event's damage is still to be taken off its sources' portions
 * @param nextPortion the first portion no choice was made for yet
 */
public record UndividedPrevention(int amount, int nextPortion) {
}
