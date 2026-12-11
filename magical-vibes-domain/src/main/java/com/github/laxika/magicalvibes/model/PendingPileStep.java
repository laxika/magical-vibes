package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;

import java.util.List;
import java.util.UUID;

/**
 * Queue-only state of a resolving {@link SeparateIntoPilesEffect} between its prompts: the separation of one group
 * (a multi-permanent or multi-graveyard choice of Pile 1) and its pile choice (a yes / no question, Yes = Pile 1).
 * Each group is chosen between right after it is separated, unless each player separates their own
 * ({@link SeparateIntoPilesEffect#separatedByTheirControllers()}): then every group is separated first, the finished
 * separations waiting in {@code awaitingChoice}, and only then are their piles chosen in the same order. The step
 * records its result once the last group's pile is chosen.
 *
 * @param effect         the resolving step
 * @param group          the objects being separated, or chosen between, now
 * @param laterGroups    the groups separated after this one
 * @param awaitingChoice the groups separated before this one, or after it, whose piles are still to be chosen, in order
 * @param chosenBefore   the piles chosen for the earlier groups
 * @param pile1Ids       Pile 1, once separated; empty before
 * @param pile2Ids       Pile 2, once separated; empty before
 */
public record PendingPileStep(SeparateIntoPilesEffect effect, Group group, List<Group> laterGroups,
                              List<Separation> awaitingChoice, List<UUID> chosenBefore,
                              List<UUID> pile1Ids, List<UUID> pile2Ids)
        implements PendingInteraction {

    /**
     * The objects of one separation, the player who separates them and the player who chooses one of their piles.
     *
     * @param separatorId who separates: the effect's controller, the player its separator names, or the objects'
     *                    controller
     * @param chooserId   who chooses a pile
     * @param objectIds   the permanents or cards separated, in the order they are offered
     */
    public record Group(UUID separatorId, UUID chooserId, List<UUID> objectIds) {

        public Group {
            objectIds = List.copyOf(objectIds);
        }
    }

    /** A group separated into its two piles. */
    public record Separation(Group group, List<UUID> pile1Ids, List<UUID> pile2Ids) {

        public Separation {
            pile1Ids = List.copyOf(pile1Ids);
            pile2Ids = List.copyOf(pile2Ids);
        }
    }

    public PendingPileStep {
        laterGroups = List.copyOf(laterGroups);
        awaitingChoice = List.copyOf(awaitingChoice);
        chosenBefore = List.copyOf(chosenBefore);
        pile1Ids = List.copyOf(pile1Ids);
        pile2Ids = List.copyOf(pile2Ids);
    }

    /** The state that asks for the separation of {@code group}, before {@code laterGroups}. */
    public static PendingPileStep separating(SeparateIntoPilesEffect effect, Group group, List<Group> laterGroups,
                                             List<Separation> awaitingChoice, List<UUID> chosenBefore) {
        return new PendingPileStep(effect, group, laterGroups, awaitingChoice, chosenBefore, List.of(), List.of());
    }

    /** The state that asks for a pile of {@code separation}, before the {@code awaitingChoice} ones. */
    public static PendingPileStep choosing(SeparateIntoPilesEffect effect, Separation separation,
                                           List<Group> laterGroups, List<Separation> awaitingChoice,
                                           List<UUID> chosenBefore) {
        return new PendingPileStep(effect, separation.group(), laterGroups, awaitingChoice, chosenBefore,
                separation.pile1Ids(), separation.pile2Ids());
    }
}
