package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VraskaSoulOfStone.class, GrizzlyBears.class, Memnite.class, Shock.class})
class VraskaSoulOfStoneTest extends BaseCardTest {

    @Test
    @DisplayName("Artifact creatures you control have vigilance, others don't")
    void artifactCreaturesYouControlHaveVigilance() {
        harness.addToBattlefield(player1, new VraskaSoulOfStone());
        Permanent memnite = harness.addToBattlefieldAndReturn(player1, new Memnite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentMemnite = harness.addToBattlefieldAndReturn(player2, new Memnite());

        assertThat(gqs.hasKeyword(gd, memnite, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentMemnite, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Casting a noncreature spell creates a 1/1 Sculpture Treasure artifact creature with vigilance")
    void noncreatureSpellCreatesSculptureTreasure() {
        harness.addToBattlefield(player1, new VraskaSoulOfStone());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Sculpture Treasure");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(gqs.isCreature(gd, token)).isTrue();
        assertThat(token.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(gqs.getEffectiveSubtypes(gd, token))
                .contains(CardSubtype.SCULPTURE, CardSubtype.TREASURE);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("The token taps and sacrifices itself for one mana of any color")
    void tokenSacrificesForAnyColorMana() {
        harness.addToBattlefield(player1, new VraskaSoulOfStone());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Sculpture Treasure");
        token.setSummoningSick(false);
        int tokenIndex = gd.playerBattlefields.get(player1.getId()).indexOf(token);

        harness.activateAbility(player1, tokenIndex, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Sculpture Treasure");
    }

    @Test
    @DisplayName("Casting a creature spell does not create a token")
    void creatureSpellDoesNotTrigger() {
        harness.addToBattlefield(player1, new VraskaSoulOfStone());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Sculpture Treasure");
    }
}
