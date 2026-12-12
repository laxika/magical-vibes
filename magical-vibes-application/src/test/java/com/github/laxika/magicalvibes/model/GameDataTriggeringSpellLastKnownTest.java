package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("A spell leaving the stack is recorded as it last existed there on the abilities it triggered")
class GameDataTriggeringSpellLastKnownTest {

    private GameData gameData;
    private UUID playerId;
    private Card bears;
    private StackEntry spell;
    private StackEntry ability;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "Player 1");
        bears = namedCard("Grizzly Bears");
        spell = new StackEntry(StackEntryType.CREATURE_SPELL, bears, playerId,
                "Grizzly Bears", List.of());
        gameData.stack.add(spell);
        ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, namedCard("The Myriad Pools"), playerId,
                "The Myriad Pools's ability", List.of());
        ability.setTriggeringSpell(spell);
        gameData.stack.add(ability);
        spell.setCastCard(bears.createRuntimeCopyWithFace(namedCard("Llanowar Elves")));
    }

    @Test
    @DisplayName("Keeps the spell as it was when the ability triggered while the spell is still on the stack")
    void spellStillOnStackIsNotRecorded() {
        assertThat(ability.getTriggeringSpellSnapshot().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("A spell removed from the stack is recorded with the changes made to it after the ability triggered")
    void removedSpellIsRecordedAsItLastExisted() {
        gameData.stack.remove(spell);

        assertThat(ability.getTriggeringSpellSnapshot().getCard().getName()).isEqualTo("Llanowar Elves");
    }

    @Test
    @DisplayName("A spell removed by a filter is recorded as it last existed")
    void spellRemovedByFilterIsRecorded() {
        gameData.stack.removeIf(entry -> entry == spell);

        assertThat(ability.getTriggeringSpellSnapshot().getCard().getName()).isEqualTo("Llanowar Elves");
    }

    @Test
    @DisplayName("A held trigger record of the spell is recorded too")
    void heldTriggerIsRecorded() {
        StackEntry held = new StackEntry(StackEntryType.ACTIVATED_ABILITY, namedCard("Other"), playerId,
                "Other's ability", List.of());
        held.setTriggeringSpell(spell);
        gameData.triggersHeldForCopies.add(held);

        gameData.stack.clear();

        assertThat(held.getTriggeringSpellSnapshot().getCard().getName()).isEqualTo("Llanowar Elves");
    }

    @Test
    @DisplayName("A later spell of the same card is a new object and leaves the older record alone")
    void sameCardCastAgainIsNotTheTriggeringSpell() {
        StackEntry recast = new StackEntry(StackEntryType.CREATURE_SPELL, bears, playerId,
                "Grizzly Bears", List.of());
        gameData.stack.remove(spell);
        gameData.stack.add(recast);
        recast.setCastCard(bears.createRuntimeCopyWithFace(namedCard("Forest Bear")));

        gameData.stack.remove(recast);

        assertThat(ability.getTriggeringSpellSnapshot().getCard().getName()).isEqualTo("Llanowar Elves");
    }

    private static Card namedCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }
}
