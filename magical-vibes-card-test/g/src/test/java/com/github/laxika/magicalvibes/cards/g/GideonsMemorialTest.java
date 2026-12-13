package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.ChandraNovicePyromancer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GideonsMemorial.class, GrizzlyBears.class, ChandraNovicePyromancer.class})
class GideonsMemorialTest extends BaseCardTest {

    @Nested
    @DisplayName("Token anthem")
    class TokenAnthem {

        @Test
        @DisplayName("Creature tokens you control get +1/+0 and have vigilance")
        void buffsOwnTokens() {
            harness.addToBattlefield(player1, new GideonsMemorial());
            Permanent token = harness.addToBattlefieldAndReturn(player1, createTokenCreature("Soldier Token", 1, 1));

            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isTrue();
        }

        @Test
        @DisplayName("Nontoken creatures are not affected")
        void doesNotBuffNontokens() {
            harness.addToBattlefield(player1, new GideonsMemorial());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
            assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isFalse();
        }

        @Test
        @DisplayName("Opponent's creature tokens are not affected")
        void doesNotBuffOpponentTokens() {
            harness.addToBattlefield(player1, new GideonsMemorial());
            Permanent token = harness.addToBattlefieldAndReturn(player2, createTokenCreature("Soldier Token", 1, 1));

            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isFalse();
        }
    }

    @Nested
    @DisplayName("Mana ability")
    class ManaAbility {

        @Test
        @DisplayName("Mana can be spent to cast a planeswalker spell")
        void paysForPlaneswalker() {
            harness.addToBattlefield(player1, new GideonsMemorial());
            harness.setHand(player1, List.of(new ChandraNovicePyromancer()));
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            harness.activateAbility(player1, 0, 0, null, null);
            harness.handleListChoice(player1, ManaColor.RED.name());
            harness.castPlaneswalker(player1, 0);

            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("Mana cannot be spent to cast a creature spell")
        void cannotPayForCreature() {
            harness.addToBattlefield(player1, new GideonsMemorial());
            harness.setHand(player1, List.of(new GrizzlyBears()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.activateAbility(player1, 0, 0, null, null);
            harness.handleListChoice(player1, ManaColor.GREEN.name());

            assertThatThrownBy(() -> harness.castCreature(player1, 0))
                    .isInstanceOf(IllegalStateException.class);
            harness.assertInHand(player1, "Grizzly Bears");
        }
    }

    @Nested
    @DisplayName("Hand ability")
    class HandAbility {

        @Test
        @DisplayName("Discarding deals 4 damage to target attacking creature")
        void damagesAttackingCreature() {
            harness.setHand(player1, List.of(new GideonsMemorial()));
            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            attacker.setAttacking(true);
            harness.addMana(player1, ManaColor.WHITE, 2);

            harness.activateHandAbility(player1, 0, attacker.getId());
            harness.assertInGraveyard(player1, "Gideon's Memorial");
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("Can target a blocking creature")
        void damagesBlockingCreature() {
            harness.setHand(player1, List.of(new GideonsMemorial()));
            Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            blocker.setBlocking(true);
            harness.addMana(player1, ManaColor.WHITE, 2);

            harness.activateHandAbility(player1, 0, blocker.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("Cannot target a creature that is neither attacking nor blocking")
        void cannotTargetIdleCreature() {
            harness.setHand(player1, List.of(new GideonsMemorial()));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.WHITE, 2);

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);
            harness.assertInHand(player1, "Gideon's Memorial");
        }
    }

    private Card createTokenCreature(String name, int power, int toughness) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setColor(CardColor.WHITE);
        card.setPower(power);
        card.setToughness(toughness);
        card.setToken(true);
        return card;
    }
}
