package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.t.TormodsCrypt;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PuppetCrafting.class, TormodsCrypt.class, GloriousAnthem.class, HolyStrength.class, RuneclawBear.class})
class PuppetCraftingTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted artifact becomes a 5/5 Construct artifact creature")
    void animatesArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new TormodsCrypt());

        castPuppetCrafting(artifact);

        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.isArtifact(gd, artifact)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, artifact, CardSubtype.CONSTRUCT)).isTrue();
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(5);
    }

    @Test
    @DisplayName("Enchanted non-Aura enchantment becomes a 5/5 creature and stays an enchantment")
    void animatesNonAuraEnchantment() {
        Permanent anthem = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());

        castPuppetCrafting(anthem);

        assertThat(gqs.isCreature(gd, anthem)).isTrue();
        assertThat(gqs.isEnchantment(gd, anthem)).isTrue();
        // 5/5 base, +1/+1 from its own anthem effect
        assertThat(gqs.getEffectivePower(gd, anthem)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, anthem)).isEqualTo(6);
    }

    @Test
    @DisplayName("Cannot enchant an Aura")
    void cannotTargetAura() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(bear.getId());
        harness.setHand(player1, List.of(new PuppetCrafting()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, aura.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot enchant a creature that is neither an artifact nor an enchantment")
    void cannotTargetPlainCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        harness.setHand(player1, List.of(new PuppetCrafting()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, bear.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("{4}{G}: returns this card from the graveyard to its owner's hand")
    void returnsFromGraveyardToHand() {
        harness.setGraveyard(player1, List.of(new PuppetCrafting()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Puppet Crafting");
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.getName().equals("Puppet Crafting"));
    }

    @Test
    @DisplayName("Graveyard ability cannot be activated without {4}{G}")
    void graveyardAbilityRequiresMana() {
        harness.setGraveyard(player1, List.of(new PuppetCrafting()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Puppet Crafting");
    }

    private void castPuppetCrafting(Permanent target) {
        harness.setHand(player1, List.of(new PuppetCrafting()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();
    }
}
