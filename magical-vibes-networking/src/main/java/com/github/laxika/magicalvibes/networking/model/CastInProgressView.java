package com.github.laxika.magicalvibes.networking.model;

/**
 * The cast an interaction prompt asks a question of, sent only to its caster: {@code card} the spell, the face being
 * cast once that face is announced and the card before; {@code step} what is asked, a {@code CastStep} name
 * ({@code FACE}, {@code MODES}, {@code X}, {@code TARGETS}, {@code PAYMENT}, ...) or, for a question a cast stops for
 * outside its steps, {@code COUNTER_TYPE}, {@code TARGET_GROUP}, {@code ALTERNATIVE_COST}, {@code COST_OBJECT}, {@code GRAVEYARD_TARGETS} or
 * {@code DEATH_REPLACEMENT}; {@code cancellable} whether a {@code CancelCastRequest} gives the cast up now.
 */
public record CastInProgressView(CardView card, String step, boolean cancellable) {
}
