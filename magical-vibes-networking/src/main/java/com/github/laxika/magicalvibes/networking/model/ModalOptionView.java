package com.github.laxika.magicalvibes.networking.model;

/**
 * One selectable mode of a modal ("choose one/two") activated ability, as shown to the client.
 * {@code needsTarget} / {@code needsSpellTarget} tell the client whether picking this mode
 * requires selecting a permanent/player target or a spell-on-stack target before activating;
 * {@code manaCost} is the mode's own total cost when it has one, and {@code null} when every mode
 * costs the ability's cost.
 */
public record ModalOptionView(String label, boolean needsTarget, boolean needsSpellTarget, String manaCost) {
}
