package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a player the effect's controller's spells and abilities can make discard: the controller themselves, or an
 * opponent with no "spells and abilities your opponents control can't cause you to discard" effect (Tamiyo, Collector
 * of Tales). Such an opponent can't choose "each player may discard their hand" (CR 608.2d), so with
 * {@code Subjects.matching(eachPlayer(), ...)} it names the players who are asked.
 */
public record PlayerCanBeMadeToDiscardPredicate() implements PlayerPredicate {
}
