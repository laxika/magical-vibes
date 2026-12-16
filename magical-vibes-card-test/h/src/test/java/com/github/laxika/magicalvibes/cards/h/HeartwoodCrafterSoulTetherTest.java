package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HeartwoodCrafterSoulTether.class, GrizzlyBears.class})
class HeartwoodCrafterSoulTetherTest extends BaseCardTest {

    @Test
    @DisplayName("Heartwood Crafter enters prepared")
    void entersPrepared() {
        Permanent crafter = castCrafter();

        assertThat(crafter.isPrepared()).isTrue();
        assertThat(crafter.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping adds colorless mana that can't be spent to cast spells from your hand")
    void manaCannotPayForHandSpell() {
        addCreatureReady(player1, new HeartwoodCrafterSoulTether());
        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its restricted mana pays for Soul Tether cast from exile, which creates a red and green Heartwood token tapping for R or G")
    void soulTetherCreatesHeartwood() {
        Permanent crafter = castCrafter();
        crafter.setSummoningSick(false);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castFromExile(player1, crafter.getPreparedSpellCardId());
        assertThat(crafter.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.NonHandSpells.class::isInstance, ManaColor.COLORLESS)).isZero();
        Permanent heartwood = findPermanent(player1, "Heartwood");
        assertThat(heartwood.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(heartwood.getCard().getColors()).containsExactlyInAnyOrder(CardColor.RED, CardColor.GREEN);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(heartwood);
        harness.activateAbility(player1, index, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(heartwood.isTapped()).isTrue();
    }

    private Permanent castCrafter() {
        harness.setHand(player1, List.of(new HeartwoodCrafterSoulTether()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Heartwood Crafter");
    }
}
