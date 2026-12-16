package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.GameData;

import java.util.function.Consumer;

/**
 * Stops a cast before it pays anything because a step its request leaves open ({@link CastAnnouncer}) closed or has
 * to be asked: {@code request} is the cast with the steps closed so far. With a {@code question} the card goes back
 * where it was and the question is begun with the stopped cast; without one the cast is made again at once with
 * {@code request}, whose closed steps change what it pays.
 */
final class CastStepStop extends RuntimeException {
    final transient CastRequest request;
    final transient Consumer<GameData.SpellCastReplay> question;

    CastStepStop(CastRequest request, Consumer<GameData.SpellCastReplay> question) {
        super(null, null, false, false);
        this.request = request;
        this.question = question;
    }
}
