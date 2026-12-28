package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.s.SkyDiamond;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BuildersBane.class, SkyDiamond.class, BayFalcon.class, RestInPeace.class})
class BuildersBaneTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys the targeted artifacts and damages each player for the ones they controlled")
    void damagesPerControllerCount() {
        Permanent a1 = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        Permanent a2 = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new SkyDiamond());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 7); // X=3: {3}{3}{R}

        harness.castSorcery(player1, 0, 3, List.of(a1.getId(), a2.getId(), own.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Sky Diamond");
        harness.assertInGraveyard(player1, "Sky Diamond");
        harness.assertLife(player2, 18); // two of their artifacts died
        harness.assertLife(player1, 19); // one of the caster's own died
    }

    @Test
    @DisplayName("A player who controlled none of the destroyed artifacts takes no damage")
    void untouchedPlayerTakesNoDamage() {
        Permanent a1 = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 3); // X=1: {1}{1}{R}

        harness.castAndResolveSorcery(player1, 0, 1, a1.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Only artifacts actually put into a graveyard this way count for damage")
    void countsOnlyArtifactsActuallyDestroyed() {
        Permanent a1 = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        Permanent a2 = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 5); // X=2

        harness.castSorcery(player1, 0, 2, List.of(a1.getId(), a2.getId()));

        // One targeted artifact leaves the battlefield before resolution.
        gd.playerBattlefields.get(player2.getId()).removeIf(p -> p.getId().equals(a2.getId()));

        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Must choose exactly X artifact targets")
    void cannotChooseFewerArtifactsThanX() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 2, List.of(artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Positive X cannot be cast without targets")
    void cannotChooseNoTargetsForPositiveX() {
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Artifacts exiled instead of entering a graveyard do not cause damage")
    @CardUsed({BuildersBane.class, SkyDiamond.class, RestInPeace.class})
    void exiledArtifactsDoNotCauseDamage() {
        harness.addToBattlefield(player1, new RestInPeace());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveSorcery(player1, 0, 1, artifact.getId());

        harness.assertNotOnBattlefield(player2, "Sky Diamond");
        harness.assertNotInGraveyard(player2, "Sky Diamond");
        assertThat(gd.findExiledCard(artifact.getCard().getId())).isNotNull();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("X=0 destroys nothing and deals no damage")
    void xZeroDoesNothing() {
        harness.addToBattlefield(player2, new SkyDiamond());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 1); // X=0: {R}

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertOnBattlefield(player2, "Sky Diamond");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A regenerated artifact survives and does not count toward damage")
    void regeneratedArtifactDoesNotCauseDamage() {
        Permanent regenerating = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        Permanent destroyed = harness.addToBattlefieldAndReturn(player2, new SkyDiamond());
        WaitingEffects.addRegenerationShields(gd, regenerating.getId(), 1);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castSorcery(player1, 0, 2, List.of(regenerating.getId(), destroyed.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(regenerating).doesNotContain(destroyed);
        assertThat(gd.regenerationShieldCount(regenerating.getId())).isZero();
        harness.assertInGraveyard(player2, "Sky Diamond");
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Cannot target a nonartifact permanent")
    void cannotTargetNonArtifact() {
        Permanent falcon = harness.addToBattlefieldAndReturn(player2, new BayFalcon());
        harness.setHand(player1, List.of(new BuildersBane()));
        harness.addMana(player1, ManaColor.RED, 3); // X=1

        UUID falconId = falcon.getId();
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, List.of(falconId)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifacts");
    }
}
