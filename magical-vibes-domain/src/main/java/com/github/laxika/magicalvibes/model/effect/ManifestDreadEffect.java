package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A player manifests dread: looks at the top two cards of their library, manifests one and puts those that weren't
 * manifested into their graveyard (CR 701.62a).
 *
 * <p>{@code player} names who does: {@link Subjects#you()} ({@link #forController()}), or another player subject
 * ({@link #by(PlayerSubject)}): "its controller manifests dread" after a destroy step is
 * {@code by(Subjects.controllerOf(Subjects.target()))}, read as the permanent last existed (CR 608.2h), "that spell's
 * controller" {@code by(Subjects.controllerOf(Subjects.targetSpell()))}, "the exiled card's owner"
 * {@code by(Subjects.ownersOf(Subjects.exiledWithSource()))}. Several players each manifest dread in turn, in the order
 * the subject names them.
 *
 * <p>The manifested permanent is the resolution's {@link StepKind#MANIFEST} step ("put a +1/+1 counter on that creature"
 * is about {@code Subjects.thisWay(StepKind.MANIFEST)}), the last player's when several manifest dread.
 *
 * @param player who manifests dread
 */
public record ManifestDreadEffect(PlayerSubject player) implements CardEffect {

    public ManifestDreadEffect {
        Objects.requireNonNull(player, "player");
    }

    /** You manifest dread. */
    public static ManifestDreadEffect forController() {
        return by(Subjects.you());
    }

    /** Each player {@code players} names manifests dread, one after another. */
    public static ManifestDreadEffect by(PlayerSubject players) {
        return new ManifestDreadEffect(players);
    }

    /**
     * The steps in which {@code playerId} manifests dread. Both cards stay in the library until one is manifested; what
     * is still there then goes to the graveyard, which is both when neither can be manifested (CR 701.40f, 701.62a).
     */
    public static List<CardEffect> stepsOf(UUID playerId) {
        PlayerSubject player = Subjects.player(playerId);
        CardSubject lookedAt = Subjects.cardsThisWay(StepKind.LOOK);
        String prompt = "Choose one of these cards to manifest. Put the other into your graveyard.";
        return List.of(
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, player).by(player),
                ChooseCardEffect.oneOf(lookedAt, "one of those cards").by(player).pickingInWholeList(prompt, prompt),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(player)
                        .manifested(),
                new PutCardsIntoGraveyardEffect(lookedAt),
                new FinishManifestDreadEffect(playerId));
    }
}
