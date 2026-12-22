package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DaruHealer;
import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.i.IllusionaryMask;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Backslide.class, DaruHealer.class, DogWalker.class, GlorySeeker.class, Humble.class,
        IllusionaryMask.class})
class BackslideTest extends BaseCardTest {

    @Test
    @DisplayName("Turns target creature with morph face down as a 2/2")
    void turnsTargetCreatureWithMorphFaceDown() {
        Permanent healer = harness.addToBattlefieldAndReturn(player2, new DaruHealer());
        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, healer.getId());

        assertThat(healer.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, healer)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, healer)).isEqualTo(2);
    }

    @Test
    @DisplayName("Can't target a creature without a morph ability")
    void cannotTargetCreatureWithoutMorph() {
        Permanent glorySeeker = harness.addToBattlefieldAndReturn(player2, new GlorySeeker());
        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, glorySeeker.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a creature with disguise, which isn't a morph ability")
    void cannotTargetCreatureWithDisguise() {
        Permanent dogWalker = harness.addToBattlefieldAndReturn(player2, new DogWalker());
        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, dogWalker.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a creature that is already face down")
    void cannotTargetCreatureAlreadyFaceDown() {
        Permanent faceDownHealer = harness.addToBattlefieldAndReturn(player2, new DaruHealer());
        faceDownHealer.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, faceDownHealer.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cycling discards Backslide and draws a card")
    void cyclingDiscardsBackslideAndDrawsACard() {
        harness.setHand(player1, List.of(new Backslide()));
        harness.setLibrary(player1, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Backslide");
        harness.assertInHand(player1, "Glory Seeker");
    }

    @Test
    @DisplayName("The creature can be turned face up again for its morph cost")
    void controllerCanTurnCreatureFaceUpAgainAfterBackslide() {
        Permanent healer = harness.addToBattlefieldAndReturn(player1, new DaruHealer());
        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, healer.getId());
        assertThat(healer.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.turnFaceUp(player1, 0);

        assertThat(healer.isFaceDown()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(healer);
    }

    @Test
    @DisplayName("Can't target a morph creature that has lost all abilities")
    void cannotTargetMorphCreatureThatHasLostAllAbilities() {
        Permanent healer = harness.addToBattlefieldAndReturn(player2, new DaruHealer());
        harness.setHand(player1, List.of(new Humble(), new Backslide()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, healer.getId());

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, healer.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(healer.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("Doesn't resolve if the target loses its morph ability in response")
    void doesNotResolveWhenTargetLosesMorphInResponse() {
        Permanent healer = harness.addToBattlefieldAndReturn(player2, new DaruHealer());
        harness.setHand(player1, List.of(new Backslide(), new Humble()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, healer.getId());

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, healer.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(healer.isFaceDown()).isFalse();
        harness.assertInGraveyard(player1, "Backslide");
    }

    @Test
    @DisplayName("A creature cast with Illusionary Mask that was turned face up once stays face down when it becomes tapped after Backslide")
    void maskNoLongerTurnsUpCreatureThatWasAlreadyTurnedFaceUp() {
        harness.addToBattlefield(player1, new IllusionaryMask());
        harness.setHand(player1, List.of(new DaruHealer()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 3, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        Permanent healer = findPermanent(player1, "Daru Healer");
        assertThat(healer.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.turnFaceUp(player1, 1);
        assertThat(healer.isFaceDown()).isFalse();

        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, healer.getId());
        assertThat(healer.isFaceDown()).isTrue();

        healer.setSummoningSick(false);
        declareAttackers(List.of(1));

        assertThat(healer.isTapped()).isTrue();
        assertThat(healer.isFaceDown()).isTrue();
    }

    @Test
    @DisplayName("Cycling discards Backslide as a cost, before the draw resolves")
    void cyclingDiscardsAsACostBeforeDrawingOnResolution() {
        harness.setHand(player1, List.of(new Backslide()));
        harness.setLibrary(player1, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);

        harness.assertInGraveyard(player1, "Backslide");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.passBothPriorities();

        harness.assertInHand(player1, "Glory Seeker");
    }
}
