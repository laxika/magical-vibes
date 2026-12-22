package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.MustAttackIfAbleEffect;

import com.github.laxika.magicalvibes.cards.b.Bullwhip;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.s.SoldeviGolem;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArgothianTreefolk.class, Bullwhip.class, BalduvianBears.class,
        ProdigalSorcerer.class, SoldeviGolem.class, AshnodsTransmogrant.class, Unsummon.class})
class ArgothianTreefolkTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents noncombat damage from an artifact source")
    void preventsArtifactAbilityDamage() {
        harness.addToBattlefield(player1, new Bullwhip());
        Permanent treefolk = addCreatureReady(player2, new ArgothianTreefolk());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, treefolk.getId());
        harness.passBothPriorities();

        assertThat(treefolk.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Does not prevent noncombat damage from a nonartifact source")
    void allowsNonartifactAbilityDamage() {
        Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        Permanent treefolk = addCreatureReady(player2, new ArgothianTreefolk());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(sorcerer), null,
                treefolk.getId());
        harness.passBothPriorities();

        assertThat(treefolk.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Prevents damage from a controlled artifact without stopping its other effects")
    void preventsOwnArtifactDamageWithoutStoppingOtherEffects() {
        harness.addToBattlefield(player1, new Bullwhip());
        Permanent treefolk = addCreatureReady(player1, new ArgothianTreefolk());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, treefolk.getId());
        harness.passBothPriorities();

        assertThat(treefolk.getMarkedDamage()).isZero();
        assertThat(gd.hasFloatingEffectOnPermanent(treefolk.getId(), MustAttackIfAbleEffect.class)).isTrue();
        harness.assertOnBattlefield(player1, "Argothian Treefolk");
    }

    @Test
    @DisplayName("Does not prevent artifact damage to another creature its controller controls")
    void doesNotProtectOtherCreatures() {
        harness.addToBattlefield(player1, new Bullwhip());
        addCreatureReady(player2, new ArgothianTreefolk());
        Permanent bears = addCreatureReady(player2, new BalduvianBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @CardUsed({AshnodsTransmogrant.class})
    @DisplayName("Prevents damage from a creature that an effect made an artifact")
    void preventsDamageFromCreatureThatBecameArtifact() {
        Permanent sorcerer = addArtifactSorcerer();
        Permanent treefolk = addCreatureReady(player2, new ArgothianTreefolk());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(sorcerer), null,
                treefolk.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(treefolk.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({AshnodsTransmogrant.class, Unsummon.class})
    @DisplayName("Prevents damage from a source that was an artifact when it left the battlefield in response")
    void preventsDamageFromDepartedSourceThatWasArtifact() {
        Permanent sorcerer = addArtifactSorcerer();
        Permanent treefolk = addCreatureReady(player2, new ArgothianTreefolk());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(sorcerer), null,
                treefolk.getId());
        harness.castAndResolveInstant(player1, 0, sorcerer.getId());
        harness.assertNotOnBattlefield(player1, "Prodigal Sorcerer");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(treefolk.getMarkedDamage()).isZero();
    }

    private Permanent addArtifactSorcerer() {
        Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        Permanent transmogrant = harness.addToBattlefieldAndReturn(player1, new AshnodsTransmogrant());
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(transmogrant), null,
                sorcerer.getId());
        harness.passBothPriorities();
        assertThat(gqs.isArtifact(gd, sorcerer)).isTrue();
        return sorcerer;
    }

    @Test
    @DisplayName("Prevents combat damage from an artifact source")
    void preventsArtifactCombatDamage() {
        Permanent treefolk = addCreatureReady(player2, new ArgothianTreefolk());
        Permanent attacker = addCreatureReady(player1, new SoldeviGolem());
        declareAttackersAndPrepareBlockers(player1,
                List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(treefolk),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));
        harness.passBothPriorities();

        assertThat(treefolk.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Does not prevent combat damage from a nonartifact source")
    void allowsNonartifactCombatDamage() {
        Permanent treefolk = addCreatureReady(player2, new ArgothianTreefolk());
        Permanent attacker = addCreatureReady(player1, new BalduvianBears());
        declareAttackersAndPrepareBlockers(player1,
                List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(treefolk),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));
        harness.passBothPriorities();

        assertThat(treefolk.getMarkedDamage()).isEqualTo(2);
    }
}
