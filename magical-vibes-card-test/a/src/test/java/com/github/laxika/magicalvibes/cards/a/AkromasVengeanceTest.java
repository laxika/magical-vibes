package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.d.DreamChisel;
import com.github.laxika.magicalvibes.cards.e.EnchantresssPresence;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.k.KamahlFistOfKrosa;
import com.github.laxika.magicalvibes.cards.r.RotlungReanimator;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AkromasVengeance.class, DarksteelIngot.class, DreamChisel.class, EnchantresssPresence.class, Forest.class,
        GlorySeeker.class, KamahlFistOfKrosa.class, RotlungReanimator.class})
class AkromasVengeanceTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys all artifacts, creatures, and enchantments")
    void destroysArtifactsCreaturesAndEnchantments() {
        harness.addToBattlefield(player1, new DreamChisel());
        harness.addToBattlefield(player1, new GlorySeeker());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new EnchantresssPresence());
        harness.addToBattlefield(player2, new GlorySeeker());
        harness.addToBattlefield(player2, new Forest());

        harness.castFromHand(player1, new AkromasVengeance(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Dream Chisel");
        harness.assertNotOnBattlefield(player1, "Glory Seeker");
        harness.assertNotOnBattlefield(player2, "Enchantress's Presence");
        harness.assertNotOnBattlefield(player2, "Glory Seeker");
        harness.assertOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Regeneration can save a destroyed permanent")
    void regenerationCanSaveAPermanent() {
        Permanent glorySeeker = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        WaitingEffects.addRegenerationShields(gd, glorySeeker.getId(), 1);

        harness.castFromHand(player1, new AkromasVengeance(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        harness.assertNotInGraveyard(player1, "Glory Seeker");
    }

    @Test
    @DisplayName("Destroys a land that has become a creature but not other lands")
    void destroysAnimatedLand() {
        harness.addToBattlefield(player1, new KamahlFistOfKrosa());
        Permanent animatedLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, 0, null, animatedLand.getId());
        harness.passBothPriorities();

        harness.castFromHand(player1, new AkromasVengeance(), "{4}{W}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(otherLand);
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Creatures destroyed together see each other die, and tokens their triggers create survive")
    void destroysSimultaneously() {
        harness.addToBattlefield(player1, new RotlungReanimator());
        harness.addToBattlefield(player2, new RotlungReanimator());

        harness.castFromHand(player1, new AkromasVengeance(), "{4}{W}{W}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(4);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Rotlung Reanimator");
        harness.assertInGraveyard(player2, "Rotlung Reanimator");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .hasSize(2).allMatch(permanent -> permanent.getCard().isToken());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .hasSize(2).allMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("An indestructible artifact survives while other artifacts are destroyed")
    void indestructibleArtifactSurvives() {
        harness.addToBattlefield(player2, new DarksteelIngot());
        harness.addToBattlefield(player2, new DreamChisel());

        harness.castFromHand(player1, new AkromasVengeance(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Darksteel Ingot");
        harness.assertInGraveyard(player2, "Dream Chisel");
    }

    @Test
    @DisplayName("Cycling {3} discards Akroma's Vengeance and draws a card")
    void cyclingDrawsACard() {
        harness.setHand(player1, List.of(new AkromasVengeance()));
        harness.setLibrary(player1, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Akroma's Vengeance");
        harness.assertInHand(player1, "Glory Seeker");
    }

    @Test
    @DisplayName("Cycling discards immediately, draws on resolution, and does not destroy permanents")
    void cyclingPaysDiscardBeforeDrawing() {
        harness.addToBattlefield(player1, new DreamChisel());
        harness.addToBattlefield(player2, new GlorySeeker());
        harness.addToBattlefield(player2, new EnchantresssPresence());
        harness.setHand(player1, List.of(new AkromasVengeance()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateHandAbility(player1, 0, null);

        harness.assertNotInHand(player1, "Akroma's Vengeance");
        harness.assertInGraveyard(player1, "Akroma's Vengeance");
        harness.assertNotInHand(player1, "Forest");

        harness.passBothPriorities();

        harness.assertInHand(player1, "Forest");
        harness.assertOnBattlefield(player1, "Dream Chisel");
        harness.assertOnBattlefield(player2, "Glory Seeker");
        harness.assertOnBattlefield(player2, "Enchantress's Presence");
    }

    @Test
    @DisplayName("Cycling cannot be activated with fewer than three mana")
    void cyclingRequiresThreeMana() {
        harness.setHand(player1, List.of(new AkromasVengeance()));
        harness.setLibrary(player1, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Akroma's Vengeance");
        harness.assertNotInGraveyard(player1, "Akroma's Vengeance");
        harness.assertNotInHand(player1, "Glory Seeker");
    }
}
