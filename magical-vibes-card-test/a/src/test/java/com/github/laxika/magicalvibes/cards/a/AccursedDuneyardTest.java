package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DrudgeSkeletons;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AccursedDuneyard.class, DrudgeSkeletons.class, FirdochCore.class, GrizzlyBears.class, Murder.class,
        Shatter.class})
class AccursedDuneyardTest extends BaseCardTest {

    @Test
    @DisplayName("Taps for one colorless mana")
    void tapsForColorlessMana() {
        Permanent duneyard = addDuneyard();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(duneyard.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Gives a creature with a listed creature type a regeneration shield")
    void regeneratesAllowedCreatureSubtype() {
        addDuneyard();
        Permanent skeletons = addCreatureReady(player1, new DrudgeSkeletons());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, skeletons.getId());
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(skeletons.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't target a creature with none of the listed creature types")
    void rejectsCreatureWithAnUnlistedSubtype() {
        addDuneyard();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Regeneration taps the creature and saves it from only the next destruction this turn")
    void savesCreatureFromOnlyTheNextDestruction() {
        Permanent duneyard = addDuneyard();
        Permanent skeletons = addCreatureReady(player1, new DrudgeSkeletons());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 1, null, skeletons.getId());
        assertThat(duneyard.isTapped()).isTrue();
        harness.passBothPriorities();
        assertThat(skeletons.isTapped()).isFalse();

        harness.setHand(player1, List.of(new Murder(), new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, skeletons.getId());

        harness.assertOnBattlefield(player1, "Drudge Skeletons");
        assertThat(skeletons.isTapped()).isTrue();

        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, skeletons.getId());

        harness.assertInGraveyard(player1, "Drudge Skeletons");
    }

    @Test
    @DisplayName("Can regenerate a creature an opponent controls")
    void regeneratesOpponentsCreature() {
        addDuneyard();
        Permanent skeletons = addCreatureReady(player2, new DrudgeSkeletons());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, skeletons.getId());
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(skeletons.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Can regenerate a noncreature permanent with a listed creature type")
    void regeneratesNoncreatureKindredPermanent() {
        addDuneyard();
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, core.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, core.getId());

        harness.assertOnBattlefield(player1, "Firdoch Core");
        assertThat(core.isTapped()).isTrue();
    }

    private Permanent addDuneyard() {
        return harness.addToBattlefieldAndReturn(player1, new AccursedDuneyard());
    }
}
