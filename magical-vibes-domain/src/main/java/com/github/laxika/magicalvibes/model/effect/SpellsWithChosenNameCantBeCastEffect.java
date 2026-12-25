package com.github.laxika.magicalvibes.model.effect;

/**
 * Static effect: spells with the name (or names) the source permanent chose ({@code permanent.chosenName} and
 * {@code secondChosenName}) can't be cast. When {@code opponentsOnly} is {@code false} the restriction is
 * symmetric — no player can cast such spells (Nevermore); when {@code true} only the controller's opponents are
 * restricted (Gideon's Intervention). With {@code landsToo}, lands with those names can't be played either
 * (Null Chamber: "spells with the chosen names can't be cast and lands with the chosen names can't be played").
 *
 * <p>The casting half is enforced in {@code CastingPermissionService.getForbiddenCardNames}; the land half in
 * {@code CastingPermissionService.isLandPlayForbiddenByChosenName}, since land plays bypass the spell-casting
 * filters.
 *
 * <p>Floated on a player by a resolution that chose the name ({@link GrantStaticEffectToPlayerEffect}, "until your next
 * turn, your opponents can't cast spells with the chosen name": Comply), it carries that name and its opponents are
 * that player's.
 *
 * @param name the name a floated copy is about, bound as it begins; {@code null} for the names the source permanent
 * chose
 */
public record SpellsWithChosenNameCantBeCastEffect(boolean opponentsOnly, boolean landsToo, String name)
        implements CardEffect {

    public SpellsWithChosenNameCantBeCastEffect {
        if (landsToo && opponentsOnly) {
            throw new IllegalArgumentException("Lands with the chosen name can't be played by any player");
        }
    }

    public SpellsWithChosenNameCantBeCastEffect() {
        this(false);
    }

    public SpellsWithChosenNameCantBeCastEffect(boolean opponentsOnly) {
        this(opponentsOnly, false, null);
    }

    /** "Spells with the chosen names can't be cast and lands with the chosen names can't be played." */
    public static SpellsWithChosenNameCantBeCastEffect spellsAndLands() {
        return new SpellsWithChosenNameCantBeCastEffect(false, true, null);
    }

    /** This rule about {@code chosenName}. */
    public SpellsWithChosenNameCantBeCastEffect about(String chosenName) {
        return new SpellsWithChosenNameCantBeCastEffect(opponentsOnly, landsToo, chosenName);
    }
}
