package com.github.laxika.magicalvibes.model;

import lombok.With;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What one {@link LinkedScope} of a permanent's abilities chose: the "as this enters, choose …" results and the choices
 * its abilities made at resolution, read by the abilities that refer to "the chosen color", "the chosen player", "the
 * chosen mode" and the like. A permanent keeps one per scope ({@link Permanent#choicesFor(String)}), so a copy reads
 * only what was chosen for its copied abilities (CR 707.7) and a gained ability only what was chosen for the abilities
 * gained with it; a choice no ability of the scope made is undefined and its reader does nothing (CR 607.5a).
 * Immutable: derive one with its {@code with...} methods.
 *
 * @param color                 the single color chosen; {@code null} when none was, or when several were (Tablet of
 *                              the Guilds keeps them in {@code colors} only)
 * @param colors                every color chosen, including {@code color}
 * @param colorChoiceMade       whether a color choice was completed, an optional empty one included
 * @param colorTimestamp        the CR 613.7 timestamp of the latest color choice, for a "becomes the chosen color"
 *                              effect (Puca's Eye), which is created when the choice is made
 * @param name                  the card name chosen
 * @param namesAtResolution     names chosen by resolving abilities during this battlefield visit
 * @param secondName            the second card name chosen when two players each name one (Null Chamber: the
 *                              controller's pick is {@code name}, the opponent's is here)
 * @param subtype               the subtype chosen
 * @param subtypeChooser        the player who secretly chose the subtype (A Killer Among Us); only they can reveal it
 * @param secondSubtype         the second subtype chosen when the card chooses two (Illusionary Terrain)
 * @param cardType              the card type chosen
 * @param number                the number chosen or noted (Shapeshifter, a noted life total); {@code null} until one
 *                              is, which is not 0: a Sanctum Prelate whose number is undefined stops no spell
 * @param manaValueParity       the mana value parity chosen
 * @param modes                 the modes chosen as the permanent entered ("choose Khans or Dragons"), in the order
 *                              chosen
 * @param modeByPlayer          the mode each player chose as the permanent entered, by player id, when each player
 *                              chooses one
 * @param players               the players chosen as the permanent entered, in the order chosen
 * @param player                "the chosen player": the one player chosen as it entered, or the player a linked
 *                              ability targeted or chose
 * @param playerChooser         the player who secretly chose the players (Guardian Archon); only they can reveal it
 * @param digits                the ten digits written down as the permanent entered (Duelists' Convocation
 *                              International)
 * @param crossedDigitPositions the positions in {@code digits} crossed out since
 */
@With
public record ScopedChoices(CardColor color, Set<CardColor> colors, boolean colorChoiceMade, long colorTimestamp,
                            String name, Set<String> namesAtResolution, String secondName, CardSubtype subtype,
                            UUID subtypeChooser, CardSubtype secondSubtype, CardType cardType, Integer number,
                            ManaValueParity manaValueParity, Set<String> modes, Map<UUID, String> modeByPlayer,
                            List<UUID> players, UUID player, UUID playerChooser, List<Integer> digits,
                            Set<Integer> crossedDigitPositions) {

    /** No choice made. */
    public static final ScopedChoices NONE = new ScopedChoices(null, Set.of(), false, 0L, null, Set.of(), null, null,
            null, null, null, null, null, Set.of(), Map.of(), List.of(), null, null, List.of(), Set.of());

    public ScopedChoices {
        colors = colors.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(colors));
        namesAtResolution = Set.copyOf(namesAtResolution);
        modes = modes.isEmpty() ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(modes));
        modeByPlayer = Map.copyOf(modeByPlayer);
        players = List.copyOf(players);
        digits = List.copyOf(digits);
        crossedDigitPositions = Set.copyOf(crossedDigitPositions);
    }

    /** These choices with {@code chosen} as the single chosen color ({@code null} clears the colors). */
    public ScopedChoices withColor(CardColor chosen) {
        return withColorAndColors(chosen, chosen == null ? Set.of() : Set.of(chosen));
    }

    /** These choices with {@code chosen} as every chosen color, keeping {@code color}. */
    public ScopedChoices withColors(Collection<CardColor> chosen) {
        return withColorAndColors(color, chosen.isEmpty() ? Set.of() : EnumSet.copyOf(chosen));
    }

    private ScopedChoices withColorAndColors(CardColor single, Set<CardColor> all) {
        return new ScopedChoices(single, all, colorChoiceMade, colorTimestamp, name, namesAtResolution, secondName,
                subtype, subtypeChooser, secondSubtype, cardType, number, manaValueParity, modes, modeByPlayer,
                players, player, playerChooser, digits, crossedDigitPositions);
    }

    /** These choices with {@code chosen} added to the names chosen at resolution. */
    public ScopedChoices withNameChosenAtResolution(String chosen) {
        Set<String> names = new HashSet<>(namesAtResolution);
        names.add(chosen);
        return withNamesAtResolution(names);
    }

    /** These choices with {@code chosen} added to the modes chosen as the permanent entered. */
    public ScopedChoices withModesAdded(Collection<String> chosen) {
        Set<String> all = new LinkedHashSet<>(modes);
        all.addAll(chosen);
        return withModes(all);
    }

    /** These choices with {@code mode} as the mode {@code playerId} chose. */
    public ScopedChoices withModeOfPlayer(UUID playerId, String mode) {
        Map<UUID, String> all = new HashMap<>(modeByPlayer);
        all.put(playerId, mode);
        return withModeByPlayer(all);
    }

    /**
     * These choices with {@code chosen} as the players {@code chooser} chose as the permanent entered; a single one
     * is also "the chosen player".
     */
    public ScopedChoices withPlayersChosen(UUID chooser, List<UUID> chosen) {
        ScopedChoices updated = withPlayers(chosen).withPlayerChooser(chooser);
        return chosen.size() == 1 ? updated.withPlayer(chosen.getFirst()) : updated;
    }

    /** These choices with {@code chosen} as the subtype {@code chooser} secretly chose. */
    public ScopedChoices withSubtypeChosenSecretly(UUID chooser, CardSubtype chosen) {
        return withSubtype(chosen).withSubtypeChooser(chooser);
    }

    /** These choices with {@code written} as the digits written down, none of them crossed out. */
    public ScopedChoices withDigitsWritten(List<Integer> written) {
        return withDigits(written).withCrossedDigitPositions(Set.of());
    }

    /** These choices with the digit at {@code position} crossed out. */
    public ScopedChoices withDigitCrossed(int position) {
        Set<Integer> crossed = new HashSet<>(crossedDigitPositions);
        crossed.add(position);
        return withCrossedDigitPositions(crossed);
    }

    /** The position of the first written digit that equals {@code digit} and isn't crossed out, or -1 when none. */
    public int uncrossedDigitPosition(int digit) {
        for (int position = 0; position < digits.size(); position++) {
            if (!crossedDigitPositions.contains(position) && digits.get(position) == digit) {
                return position;
            }
        }
        return -1;
    }
}
