package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MedicsKitesail.class, GrizzlyBears.class})
class MedicsKitesailTest extends BaseCardTest {

    @Test
    @DisplayName("Equip attaches it and the creature gets +1/+0 and flying")
    void equipGrantsBoostAndFlying() {
        Permanent kitesail = harness.addToBattlefieldAndReturn(player1, new MedicsKitesail());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(kitesail);
        harness.activateAbility(player1, index, null, creature.getId());
        harness.passBothPriorities();

        assertThat(kitesail.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Attacking with the equipped creature gains its controller 1 life")
    void attackGainsLife() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent creature = gd.playerBattlefields.get(player1.getId()).get(0);
        Permanent kitesail = harness.addToBattlefieldAndReturn(player1, new MedicsKitesail());
        kitesail.setAttachedTo(creature.getId());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("An unequipped creature gains no life when it attacks")
    void unequippedCreatureGainsNoLife() {
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new MedicsKitesail());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }
}
