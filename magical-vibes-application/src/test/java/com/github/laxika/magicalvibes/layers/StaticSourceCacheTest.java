package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.a.Anger;
import com.github.laxika.magicalvibes.cards.a.AnimateArtifact;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Maro;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PowerToughnessBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Behavior tests for the static-ability sources collected once for a finished layered board and shared by every
 * permanent finished on it ({@code PermanentFinisher}): what depends on the permanent being assembled — its
 * controller, and so whether a "creatures you control" source applies to it — is still judged per permanent, and a
 * scope that changes the game state under a cached collection fails in test JVMs instead of reading stale sources.
 */
@CardUsed({Anger.class, GloriousAnthem.class, GrizzlyBears.class, Mountain.class})
class StaticSourceCacheTest extends BaseCardTest {

    private Permanent add(Player player, Card card) {
        card.setOwnerId(player.getId());
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player.getId()).add(perm);
        return perm;
    }

    @Test
    void sharedSourcesStillApplyOnlyToTheirControllersCreatures() {
        add(player1, new GloriousAnthem());
        Permanent ownBear = add(player1, new GrizzlyBears());
        Permanent opponentBear = add(player2, new GrizzlyBears());

        List<Integer> powers = gqs.withQueryScope(gd, () -> List.of(
                gqs.getEffectivePower(gd, opponentBear),
                gqs.getEffectivePower(gd, ownBear),
                gqs.getEffectivePower(gd, opponentBear)));

        assertThat(powers).containsExactly(2, 3, 2);
    }

    @Test
    void sharedSourcesBoostEveryCreatureAssembledInOneScope() {
        add(player1, new GloriousAnthem());
        List<Permanent> bears = List.of(
                add(player1, new GrizzlyBears()), add(player1, new GrizzlyBears()), add(player1, new GrizzlyBears()));

        List<Integer> toughnesses = gqs.withQueryScope(gd, () -> bears.stream()
                .map(bear -> gqs.getEffectiveToughness(gd, bear)).toList());

        assertThat(toughnesses).containsExactly(3, 3, 3);
    }

    @Test
    void sharedGraveyardSourceAppliesOnlyToItsOwnersCreatures() {
        Card anger = new Anger();
        anger.setOwnerId(player1.getId());
        gd.playerGraveyards.get(player1.getId()).add(anger);
        add(player1, new Mountain());
        Permanent ownBear = add(player1, new GrizzlyBears());
        Permanent otherOwnBear = add(player1, new GrizzlyBears());
        Permanent opponentBear = add(player2, new GrizzlyBears());

        List<Boolean> haste = gqs.withQueryScope(gd, () -> List.of(
                gqs.hasKeyword(gd, ownBear, Keyword.HASTE),
                gqs.hasKeyword(gd, opponentBear, Keyword.HASTE),
                gqs.hasKeyword(gd, otherOwnBear, Keyword.HASTE)));

        assertThat(haste).containsExactly(true, false, true);
    }

    @Test
    void sourcesAreCollectedAgainInTheNextScope() {
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.withQueryScope(gd, () -> gqs.getEffectivePower(gd, bear))).isEqualTo(2);

        add(player1, new GloriousAnthem());

        assertThat(gqs.withQueryScope(gd, () -> gqs.getEffectivePower(gd, bear))).isEqualTo(3);
    }

    @Test
    @DisplayName("A source that left the battlefield no longer applies to the permanents it boosted")
    void aSourceThatLeftNoLongerApplies() {
        Permanent anthem = add(player1, new GloriousAnthem());
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(anthem);

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
    }

    @Test
    @DisplayName("A source that lost its abilities applies again once the effect that took them ended")
    void aSourceAppliesAgainOnceItHasItsAbilitiesBack() {
        Permanent anthem = add(player1, new GloriousAnthem());
        Permanent bear = add(player1, new GrizzlyBears());
        FloatingContinuousEffect loss = new FloatingContinuousEffect(UUID.randomUUID(), "Humble", null,
                player2.getId(), new LosesAllAbilitiesEffect(Subjects.target()), anthem.getId(), null, null,
                Duration.UNTIL_END_OF_TURN, 0);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);

        gd.addFloatingEffect(loss);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);

        gd.floatingEffects.clear();
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
    }

    @Test
    @DisplayName("An artifact creature that left keeps its own power and toughness while Animate Artifact still names it")
    void animateArtifactDoesNotResizeAnArtifactCreatureThatLeft() {
        Permanent ornithopter = add(player1, new Ornithopter());
        Permanent aura = add(player1, new AnimateArtifact());
        aura.setAttachedTo(ornithopter.getId());
        assertThat(gqs.getEffectiveToughness(gd, ornithopter)).isEqualTo(2);

        gd.playerBattlefields.get(player1.getId()).remove(ornithopter);

        assertThat(gqs.getEffectiveToughness(gd, ornithopter)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature as large as its controller's hand changes with the hand")
    void aCreatureTheSizeOfAHandFollowsTheHand() {
        Permanent maro = add(player1, new Maro());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(1);

        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(2);
    }

    @Test
    @DisplayName("A boost until end of turn counts at once and ends with its effect")
    void aBoostUntilEndOfTurnCountsAtOnce() {
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);

        gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Giant Growth", null,
                player1.getId(), new PowerToughnessBoostEffect(3, 3), bear.getId(), null, null,
                Duration.UNTIL_END_OF_TURN, 0));
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(5);

        gd.floatingEffects.clear();
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
    }

    @Test
    void changingTheBoardInsideOneScopeFailsTheVerification() {
        assumeTrue(Boolean.getBoolean("verifyStaticSourceCache"), "test JVMs run with -DverifyStaticSourceCache=true");
        Permanent bear = add(player1, new GrizzlyBears());
        Permanent otherBear = add(player1, new GrizzlyBears());

        assertThatThrownBy(() -> gqs.withQueryScope(gd, () -> {
            gqs.getEffectivePower(gd, bear);
            add(player1, new GloriousAnthem());
            return gqs.getEffectivePower(gd, otherBear);
        })).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("static-ability sources changed on one layered board");
    }
}
