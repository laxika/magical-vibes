package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.rules.AbilityResolutionHistory;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.SacrificeHistory;
import com.github.laxika.magicalvibes.model.rules.StackHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaSpentOnCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.AmountAtLeast;
import com.github.laxika.magicalvibes.model.condition.VoteResult;
import com.github.laxika.magicalvibes.model.condition.APlayerControlsMoreCreaturesThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.condition.APlayerHasMoreCardsInHandThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.condition.APlayerHasMoreLifeThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.effect.RemoveDamageFromTargetLandInsteadOfNextDestructionEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerIsMonarch;
import com.github.laxika.magicalvibes.model.condition.FirstUpkeepThisTurn;
import com.github.laxika.magicalvibes.model.condition.ActivationCount;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerControlsMoreLandsThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerHandAtLeast;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerHandAtMost;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerHandEmpty;
import com.github.laxika.magicalvibes.model.condition.AllBendingTypesCompletedThisTurn;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AllMatchingCreaturesAttack;
import com.github.laxika.magicalvibes.model.condition.AllNonartifactCreaturesShareColor;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AnOpponentDiscardedCardThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnOpponentHandEmpty;
import com.github.laxika.magicalvibes.model.condition.AnOpponentHasMoreCardsInHandThanController;
import com.github.laxika.magicalvibes.model.condition.AnOpponentHasMoreLifeThanController;
import com.github.laxika.magicalvibes.model.condition.AnOpponentLifeAtMost;
import com.github.laxika.magicalvibes.model.condition.AnOpponentLifeAtOrBelowHalfStartingLife;
import com.github.laxika.magicalvibes.model.condition.AnotherCreatureDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnotherCreatureOnBattlefield;
import com.github.laxika.magicalvibes.model.condition.AnotherPermanentEnteredLastTurn;
import com.github.laxika.magicalvibes.model.condition.AnotherPermanentEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnyGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.AnyLibraryAtMost;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerControlsNoPermanent;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerControlsPermanentCount;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerControlsPermanentCountAtMost;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerDealtCombatDamageAtLeastThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerDealtCombatDamageBySubtypeThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerDiscardedCardThisTurn;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerHandAtMost;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerLostLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.AtLeastPlayersLostGame;
import com.github.laxika.magicalvibes.model.condition.ArtifactOrCreaturePutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.AttachedPermanentControllerControlsNoOther;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsOpponent;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsMonarch;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentAttackedTargetMatches;
import com.github.laxika.magicalvibes.model.condition.AttacksAlone;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetMatches;
import com.github.laxika.magicalvibes.model.condition.AttackedWithCreaturesOfSubtypeThisTurn;
import com.github.laxika.magicalvibes.model.condition.AttackedWithCreaturesThisTurn;
import com.github.laxika.magicalvibes.model.condition.AttackedWithTokenThisTurn;
import com.github.laxika.magicalvibes.model.condition.AttackedWithCommanderThisTurn;
import com.github.laxika.magicalvibes.model.condition.AttackingCreaturesTotalPowerAtLeast;
import com.github.laxika.magicalvibes.model.condition.AttackingCreaturesGreaterThanSourceCounters;
import com.github.laxika.magicalvibes.model.condition.AttacksEnchantedPlayer;
import com.github.laxika.magicalvibes.model.condition.AttackingPlayerIsOpponent;
import com.github.laxika.magicalvibes.model.condition.AttackedOpponentHasMoreLifeThanAnotherOpponent;
import com.github.laxika.magicalvibes.model.condition.AttackedPlayerPoisoned;
import com.github.laxika.magicalvibes.model.condition.AttacksPlayerAlone;
import com.github.laxika.magicalvibes.model.condition.BasicLandTypesAmongControlledLandsAtLeast;
import com.github.laxika.magicalvibes.model.condition.BeholdCostPaid;
import com.github.laxika.magicalvibes.model.condition.BlockPairLesserPower;
import com.github.laxika.magicalvibes.model.condition.BlockedByMinCreatures;
import com.github.laxika.magicalvibes.model.condition.BuybackPaid;
import com.github.laxika.magicalvibes.model.condition.CameUnderControlSinceLastUpkeep;
import com.github.laxika.magicalvibes.model.condition.CameUnderControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CanBeholdSubtype;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDiscardedCardThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardsInHandAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardsInHandAtMost;
import com.github.laxika.magicalvibes.model.condition.CardsInExileAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardsInExileMatchingAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardPutIntoExileThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardsInHandMatchingAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardsInHandGraveyardAndLibraryMatchingAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardsInLibraryAtLeast;
import com.github.laxika.magicalvibes.model.condition.NoCardsInLibraryMatching;
import com.github.laxika.magicalvibes.model.condition.ControllerHasMoreCardsInLibraryThanTargetPlayer;
import com.github.laxika.magicalvibes.model.condition.StartingDeckAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardDirectlyAboveSelfInGraveyard;
import com.github.laxika.magicalvibes.model.condition.CardTypesAmongCardsInGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardTypesAmongControlledPermanentsAndGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.CardsAboveSelfInGraveyard;
import com.github.laxika.magicalvibes.model.condition.CardsExiledThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardsLeftGraveyardAtLeastThisTurn;
import com.github.laxika.magicalvibes.model.condition.CardsLeftGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.condition.CastDuringMainPhase;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.CastForForetellCost;
import com.github.laxika.magicalvibes.model.condition.CastForMadnessCost;
import com.github.laxika.magicalvibes.model.condition.CastForProwlCost;
import com.github.laxika.magicalvibes.model.condition.CastUsingWebSlinging;
import com.github.laxika.magicalvibes.model.condition.CastForSpectacleCost;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.condition.CastNotFromHand;
import com.github.laxika.magicalvibes.model.condition.ChosenPlayerControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.ChosenColorStrictlyMostCommonAmongOpponentNontokens;
import com.github.laxika.magicalvibes.model.condition.CollectEvidenceCostPaid;
import com.github.laxika.magicalvibes.model.condition.ColorMostCommonAmongAllPermanents;
import com.github.laxika.magicalvibes.model.condition.ColorSpentToCast;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.ControllerCastAnotherSpellThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCastSpellFromGraveyardOrActivatedGraveyardAbilityThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerAndEnchantedPlayerAttackEachOther;
import com.github.laxika.magicalvibes.model.condition.ControllerCastFourOrMoreSpellsThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCycledCardNamedAtLeastThisGame;
import com.github.laxika.magicalvibes.model.condition.ControllerCycledAtLeastCardsThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCastSpellThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerHasNotCastSpellThisGame;
import com.github.laxika.magicalvibes.model.condition.ControllerHasInitiative;
import com.github.laxika.magicalvibes.model.condition.ControllerIsMonarch;
import com.github.laxika.magicalvibes.model.condition.ControllerIsStartingPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerIsNotStartingPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerCastTwoOrMoreSpellsThisTurn;
import com.github.laxika.magicalvibes.model.condition.CommittedCrimeThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledDragonAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledMountAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledFaerieAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledModifiedCreatureAsCast;
import com.github.laxika.magicalvibes.model.condition.NoManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.ControllerCastThreeOrMoreSpellsThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCreatureSpellCounteredByOpponentThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerCreatedTokenThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerControlledPermanentExploredThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDidntPlayCardFromExileThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsCommander;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsOwnCommander;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsFewerCreaturesThanEachOpponent;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsMoreLandsThanOpponent;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsMorePermanentsThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerHasAtLeastOpponents;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsPrimeNumberOfLands;
import com.github.laxika.magicalvibes.model.condition.ControllerDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerControlledSourcesDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.RedSourcesControlledDealtNoncombatDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerWasNotDealtCombatDamageSinceLastTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerWasAttackedByPlayerLastTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerWasNotStartingPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerHadNoCardsInHandAtTurnStart;
import com.github.laxika.magicalvibes.model.condition.ControllerWasMonarchAtTurnStart;
import com.github.laxika.magicalvibes.model.condition.ControllerDealtDamageByAtLeastCreaturesThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDrewAtLeastCardsThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDrewAtLeastCardsLastTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSacrificedPermanentSubtypeAtLeastThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSacrificedArtifactThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerDidntLoseLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerEnergyAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControllerHasNoLandCardsInHand;
import com.github.laxika.magicalvibes.model.condition.ControllerHasMoreCardsInHandThanEachOpponent;
import com.github.laxika.magicalvibes.model.condition.ControllerHandEmpty;
import com.github.laxika.magicalvibes.model.condition.ControllerMaximumHandSizeOtherThanSeven;
import com.github.laxika.magicalvibes.model.condition.ControllerOwnsCardInExile;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerHandEmpty;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerHasRadCounters;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerHasMoreCardsInHandThanController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerControlsMoreCreaturesThanController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerControlsMoreLandsThanController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerAttackedControllerDuringLastTurn;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsAfraidOfController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsActivePlayer;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIs;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsChosenPlayer;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerLifeTotalEquals;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerLifeAtMost;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerLostLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerTurn;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerMatches;
import com.github.laxika.magicalvibes.model.condition.PermanentMatches;
import com.github.laxika.magicalvibes.model.condition.PlayerMatches;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerCouldCastSorcery;
import com.github.laxika.magicalvibes.model.condition.StackIsEmpty;
import com.github.laxika.magicalvibes.model.condition.SourceHasAtLeastAttachedEquipment;
import com.github.laxika.magicalvibes.model.condition.NoCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.condition.NoCreaturesAttackedThisTurn;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerOrControllerHasMoreLifeThanController;
import com.github.laxika.magicalvibes.model.condition.ControllerHasMoreLifeThanAnOpponent;
import com.github.laxika.magicalvibes.model.condition.ControllerLifeAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControllerLifeAtMost;
import com.github.laxika.magicalvibes.model.condition.ControllerLifeBelowStartingLife;
import com.github.laxika.magicalvibes.model.condition.ControllerMainPhase;
import com.github.laxika.magicalvibes.model.condition.ControllerRingLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControllerEndStep;
import com.github.laxika.magicalvibes.model.condition.OpponentEndStep;
import com.github.laxika.magicalvibes.model.condition.ControllerScriedThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSurveiledThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerLostLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceIsSolved;
import com.github.laxika.magicalvibes.model.condition.ControllerLostLifeLastTurn;
import com.github.laxika.magicalvibes.model.condition.EachPlayerLifeAtMost;
import com.github.laxika.magicalvibes.model.condition.ControllerOwnTurnCountAtMost;
import com.github.laxika.magicalvibes.model.condition.ControllerPlayedOrCastFromOutsideHandThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerPlayedAtLeastLandsThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSacrificedPermanentThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSacrificedNontokenPermanentThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSacrificedPermanentsAtLeastThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerUnspentManaAtLeast;
import com.github.laxika.magicalvibes.model.condition.ColorsAmongControlledPermanentsAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControlledCreatureCounterCountAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControlledCreatureCounterKindsAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControlledCreaturesTotalPowerAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControlledCreaturesTotalToughnessAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControlledOtherPermanentsPlusGraveyardCardsAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControlledPermanentCounterTotalAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsMoreCreaturesThanTargetSpellController;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCityBlessing;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCompletedDungeon;
import com.github.laxika.magicalvibes.model.condition.ControllerHasBoon;
import com.github.laxika.magicalvibes.model.condition.ControllerHasEmblem;
import com.github.laxika.magicalvibes.model.condition.ControllerHasEnduringStory;
import com.github.laxika.magicalvibes.model.condition.ControllerLostGameThisMatch;
import com.github.laxika.magicalvibes.model.condition.ControlsAnotherPermanent;
import com.github.laxika.magicalvibes.model.condition.ControlsCreatureWithGreatestPower;
import com.github.laxika.magicalvibes.model.condition.ControlsCreatureWithGreatestToughness;
import com.github.laxika.magicalvibes.model.condition.ControlsCreaturesSharingCreatureType;
import com.github.laxika.magicalvibes.model.condition.ControlsDistinctPermanentNamesCount;
import com.github.laxika.magicalvibes.model.condition.ControlsDistinctUnlockedRoomNamesCount;
import com.github.laxika.magicalvibes.model.condition.ControlsEachCreatureWithGreatestPower;
import com.github.laxika.magicalvibes.model.condition.ControlsMoreCreaturesThanOpponent;
import com.github.laxika.magicalvibes.model.condition.ControlsOtherPermanentCount;
import com.github.laxika.magicalvibes.model.condition.ControlsOtherThanTriggeringPermanentCount;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCountAtMost;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentsWithDifferentNames;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentsWithSameName;
import com.github.laxika.magicalvibes.model.condition.ControlsUnlockedRoomDoorsCount;
import com.github.laxika.magicalvibes.model.condition.ControlsVillainWithGreaterManaValueThanTarget;
import com.github.laxika.magicalvibes.model.condition.CoolnessAtLeast;
import com.github.laxika.magicalvibes.model.condition.Coven;
import com.github.laxika.magicalvibes.model.condition.CreatureAttackingController;
import com.github.laxika.magicalvibes.model.condition.CreatureAttackingAndCreatureBlocking;
import com.github.laxika.magicalvibes.model.condition.SourceAttacksActivatingPlayer;
import com.github.laxika.magicalvibes.model.condition.CreatureCardPutIntoYourGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureCardLeftGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureCardsPutIntoGraveyardThisTurnAtLeast;
import com.github.laxika.magicalvibes.model.condition.CreatureDeathsThisTurnAtLeast;
import com.github.laxika.magicalvibes.model.condition.CreatureDiedUnderOpponentControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureDiedUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureOfSubtypeDiedUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureSubtypeDiedUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.ModifiedCreatureDiedUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureLeftBattlefieldUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreatureWithDifferentNameDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.CreaturesDiedThisTurnAtLeast;
import com.github.laxika.magicalvibes.model.condition.DealtDamageByRedSpellThisTurn;
import com.github.laxika.magicalvibes.model.condition.DefendingPlayerControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.DefendingPlayerControlsMoreLandsThanController;
import com.github.laxika.magicalvibes.model.condition.DefendingPlayerHandAtMost;
import com.github.laxika.magicalvibes.model.condition.DefendingPlayerHasMoreCardsInHandThanController;
import com.github.laxika.magicalvibes.model.condition.DefendingPlayerPoisoned;
import com.github.laxika.magicalvibes.model.condition.Delirium;
import com.github.laxika.magicalvibes.model.condition.DescendedThisTurn;
import com.github.laxika.magicalvibes.model.condition.DevotionToColorAtLeast;
import com.github.laxika.magicalvibes.model.condition.DevotionToColorAtLeastCardsInLibrary;
import com.github.laxika.magicalvibes.model.condition.DevotionToColorsAtLeast;
import com.github.laxika.magicalvibes.model.condition.DevouredCreature;
import com.github.laxika.magicalvibes.model.condition.DidntActivateLoyaltyAbilityThisTurn;
import com.github.laxika.magicalvibes.model.condition.DidntAttack;
import com.github.laxika.magicalvibes.model.condition.DidntGainLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.DidntPlayLandThisTurn;
import com.github.laxika.magicalvibes.model.condition.DistinctManaValuesAmongCardsInGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.DuringCombat;
import com.github.laxika.magicalvibes.model.condition.DuringDeclareAttackers;
import com.github.laxika.magicalvibes.model.condition.DuringYourDeclareBlockers;
import com.github.laxika.magicalvibes.model.condition.DuringYourUntapStep;
import com.github.laxika.magicalvibes.model.condition.DuringYourDrawStep;
import com.github.laxika.magicalvibes.model.condition.Enchanted;
import com.github.laxika.magicalvibes.model.condition.EnchantedByAtLeastAuras;
import com.github.laxika.magicalvibes.model.condition.EnchantedCreatureDidntAttack;
import com.github.laxika.magicalvibes.model.condition.EnchantedCreaturePowerAtLeast;
import com.github.laxika.magicalvibes.model.condition.EnchantedPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.EnchantmentPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.LandPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.ExiledCardTypeThreshold;
import com.github.laxika.magicalvibes.model.condition.EndStepPlayerDidntCastSpell;
import com.github.laxika.magicalvibes.model.condition.EnteredFromZone;
import com.github.laxika.magicalvibes.model.condition.Equipped;
import com.github.laxika.magicalvibes.model.condition.EquippedCreatureDidntDealCombatDamageToCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.EquippedCreatureHasAtLeastEquipment;
import com.github.laxika.magicalvibes.model.condition.EventValueAtLeast;
import com.github.laxika.magicalvibes.model.condition.ExactlyAttackers;
import com.github.laxika.magicalvibes.model.condition.ExtraTurn;
import com.github.laxika.magicalvibes.model.condition.FaceDownCreatureEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.FaceDownPermanentEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.FirstCombatPhase;
import com.github.laxika.magicalvibes.model.condition.Freerunning;
import com.github.laxika.magicalvibes.model.condition.FullParty;
import com.github.laxika.magicalvibes.model.condition.GainedLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.GiantWizardOrSpellDealtDamageToTargetThisTurn;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.condition.HasAttacker;
import com.github.laxika.magicalvibes.model.condition.ImprintedCardMatches;
import com.github.laxika.magicalvibes.model.condition.ImprintedCardNameMatchesEnteringPermanent;
import com.github.laxika.magicalvibes.model.condition.IsNight;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.condition.MinimumAttackers;
import com.github.laxika.magicalvibes.model.condition.MinimumAttackersThisCombat;
import com.github.laxika.magicalvibes.model.condition.MinimumAttackingCreaturesOfSubtype;
import com.github.laxika.magicalvibes.model.condition.MinimumMatchingAttackers;
import com.github.laxika.magicalvibes.model.condition.Morbid;
import com.github.laxika.magicalvibes.model.condition.NoMonarch;
import com.github.laxika.magicalvibes.model.condition.NoOtherPermanent;
import com.github.laxika.magicalvibes.model.condition.NoPlayerHasCardsInHand;
import com.github.laxika.magicalvibes.model.condition.NoSpellsCastLastTurn;
import com.github.laxika.magicalvibes.model.condition.NonSubtypeCreatureDiedUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.NonZombieCreatureDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.NoncreaturePermanentDestroyedByOpponentThisTurn;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.condition.NotKicked;
import com.github.laxika.magicalvibes.model.condition.NthAbilityResolutionThisTurn;
import com.github.laxika.magicalvibes.model.condition.OilCounterEventThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentAttacksPlaneswalker;
import com.github.laxika.magicalvibes.model.condition.PlaneswalkedToPlaneThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentAttacksWithAtLeastCreatures;
import com.github.laxika.magicalvibes.model.condition.OpponentsAttackWithAtLeastCreatures;
import com.github.laxika.magicalvibes.model.condition.OpponentCastSpellThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentCastThreeOrMoreSpellsThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentCastTwoOrMoreSpellsThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentControlsMoreCreatures;
import com.github.laxika.magicalvibes.model.condition.OpponentControlsMoreLands;
import com.github.laxika.magicalvibes.model.condition.OpponentControlsNoPermanent;
import com.github.laxika.magicalvibes.model.condition.OpponentControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.OpponentControlsPermanentCount;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtCombatDamageByLegendaryCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtCombatDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentDrewAtLeastCardsThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentGainedLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtNoncombatDamageLastTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtNoncombatDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentLostLifeLastTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentLostLifeThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentOwnsCardInExile;
import com.github.laxika.magicalvibes.model.condition.OpponentPermanentDealtExcessDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentPermanentEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentPoisoned;
import com.github.laxika.magicalvibes.model.condition.OpponentPutThreeOrMoreCardsIntoGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.condition.OpponentSearchedLibraryThisTurn;
import com.github.laxika.magicalvibes.model.condition.Overloaded;
import com.github.laxika.magicalvibes.model.condition.TriggeringSpellMatches;
import com.github.laxika.magicalvibes.model.condition.OwnsCardInAllZones;
import com.github.laxika.magicalvibes.model.condition.PermanentEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentLeftBattlefieldUnderYourControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentPutIntoYourHandFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentTurnedFaceUpThisTurn;
import com.github.laxika.magicalvibes.model.condition.PermanentTypesInGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.PlayerAttacksOneOrMoreOfYourOpponents;
import com.github.laxika.magicalvibes.model.condition.AttackersHavePowerOrToughnessEqualToSourceChosenNumber;
import com.github.laxika.magicalvibes.model.condition.PlayerAttacksNotController;
import com.github.laxika.magicalvibes.model.condition.PlusOnePlusOneCounterPutOnControlledPermanentThisTurn;
import com.github.laxika.magicalvibes.model.condition.PlusOnePlusOneCounterPutOnCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.PutCounterCostPaid;
import com.github.laxika.magicalvibes.model.condition.PutCounterOnCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.PutCounterOnSourceThisTurn;
import com.github.laxika.magicalvibes.model.condition.Raid;
import com.github.laxika.magicalvibes.model.condition.RepeatedAdditionalCostPaid;
import com.github.laxika.magicalvibes.model.condition.CasualtyCostPaid;
import com.github.laxika.magicalvibes.model.condition.RevealCardFromHandCostPaid;
import com.github.laxika.magicalvibes.model.condition.SacrificedCardMatches;
import com.github.laxika.magicalvibes.model.condition.SelfDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfDealtDamageToCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfDealtDamageToOpponentThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceDealtDamageToTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceKeepsPermanentPhasedOut;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerAttackedBySubtypeControllerControlledThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfHasKeyword;
import com.github.laxika.magicalvibes.model.condition.SelfWasDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.condition.SnowManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.SourceAddedManaThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceExertedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedBattleThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackingPlayer;
import com.github.laxika.magicalvibes.model.condition.SourceCardToughnessAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedDuringControllersLastTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedOrBlockedThisCombat;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedOrBlockedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisCombat;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceBlockedOrWasBlockedByColorThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceBlocksWithAtLeastAndOnlyMatchingBlockers;
import com.github.laxika.magicalvibes.model.condition.SourceCanSoulbond;
import com.github.laxika.magicalvibes.model.condition.SourceCardInCommandZone;
import com.github.laxika.magicalvibes.model.condition.SourceCardInGraveyard;
import com.github.laxika.magicalvibes.model.condition.SourceCardInExile;
import com.github.laxika.magicalvibes.model.condition.SourceCardInExileWithCounter;
import com.github.laxika.magicalvibes.model.condition.SourceCardOnBattlefield;
import com.github.laxika.magicalvibes.model.condition.SourceCardSuspended;
import com.github.laxika.magicalvibes.model.condition.SourceCounterCountParity;
import com.github.laxika.magicalvibes.model.condition.SourcePowerParity;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.condition.SourceClassLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceIntensityThreshold;
import com.github.laxika.magicalvibes.model.condition.SourceDamagedCreatureDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceEnteredThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceExiledCardsThreshold;
import com.github.laxika.magicalvibes.model.condition.SourceExiledCardsMatchingAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceExiledDifferentManaValuesThreshold;
import com.github.laxika.magicalvibes.model.condition.SourceHasChosenMode;
import com.github.laxika.magicalvibes.model.condition.SourceHasColor;
import com.github.laxika.magicalvibes.model.condition.SourceHasDealtDamage;
import com.github.laxika.magicalvibes.model.condition.SourceHasSubtype;
import com.github.laxika.magicalvibes.model.condition.SourceMatchesPermanentPredicate;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttached;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttackingOrBlocking;
import com.github.laxika.magicalvibes.model.condition.SourceIsBlocked;
import com.github.laxika.magicalvibes.model.condition.SourceIsCreature;
import com.github.laxika.magicalvibes.model.condition.SourceIsEnchantment;
import com.github.laxika.magicalvibes.model.condition.SourceIsFaceDown;
import com.github.laxika.magicalvibes.model.condition.SourceIsHarnessed;
import com.github.laxika.magicalvibes.model.condition.SourceIsMonstrous;
import com.github.laxika.magicalvibes.model.condition.SourceIsMotivated;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.condition.SourceIsPaired;
import com.github.laxika.magicalvibes.model.condition.SourcePairedWithSoulboundCreature;
import com.github.laxika.magicalvibes.model.condition.SourceIsRingBearer;
import com.github.laxika.magicalvibes.model.condition.SourceIsRenowned;
import com.github.laxika.magicalvibes.model.condition.SourceIsSaddled;
import com.github.laxika.magicalvibes.model.condition.SourceIsPrepared;
import com.github.laxika.magicalvibes.model.condition.SourceIsSuspected;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.condition.SourceRemainsTapped;
import com.github.laxika.magicalvibes.model.condition.SourceLibraryPlayPermissionUsedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceIsToken;
import com.github.laxika.magicalvibes.model.condition.SourcePowerAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceToughnessAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceEntryCostPaid;
import com.github.laxika.magicalvibes.model.condition.SourceRegeneratedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.condition.SourceStartedTurnUntapped;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.condition.SourceWasBlockedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceWasCrewedBySubtypeThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceWasSecondSpellCastThisTurn;
import com.github.laxika.magicalvibes.model.condition.SpellCreatureManaSpentAtLeast;
import com.github.laxika.magicalvibes.model.condition.SpellManaSpentAtLeast;
import com.github.laxika.magicalvibes.model.condition.SpellManaSpentGreaterThanSourcePower;
import com.github.laxika.magicalvibes.model.condition.SpellManaSpentGreaterThanSourceToughness;
import com.github.laxika.magicalvibes.model.condition.SpellManaValueEqualsSourceCounters;
import com.github.laxika.magicalvibes.model.condition.SpellXAtLeast;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardManaValueAtLeast;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardManaValueEqualsStepAmount;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardManaValueAtMost;
import com.github.laxika.magicalvibes.model.condition.TargetManaValueAtMostControllerGraveyardCount;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentManaValueAtMostColorsSpent;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentManaValueEqualsControllerUnspentMana;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsActive;
import com.github.laxika.magicalvibes.model.condition.TargetSpellCanBeCountered;
import com.github.laxika.magicalvibes.model.condition.TargetSpellManaSpentLessThanManaValue;
import com.github.laxika.magicalvibes.model.condition.TargetSpellManaValueAtMostGreatestControlledPermanentManaValue;
import com.github.laxika.magicalvibes.model.condition.TargetSpellMatches;
import com.github.laxika.magicalvibes.model.condition.TargetSpellNoManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.TargetSpellSharesColorWithControlledCreature;
import com.github.laxika.magicalvibes.model.condition.TargetSpellWouldDestroyLandYouControl;
import com.github.laxika.magicalvibes.model.condition.TargetToughnessAtMostControllerGraveyardCount;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryColor;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryMatchesPredicate;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryType;
import com.github.laxika.magicalvibes.model.condition.TotalCreatureCardsInGraveyardsAtLeast;
import com.github.laxika.magicalvibes.model.condition.TotalPermanentCountEven;
import com.github.laxika.magicalvibes.model.condition.TreasureManaSpentToActivate;
import com.github.laxika.magicalvibes.model.condition.TreasureManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasKeyword;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardInExile;
import com.github.laxika.magicalvibes.model.condition.CardsStillInZone;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardMatches;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardManaValueIsUncrossedChosenDigit;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasSubtype;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentPowerAtLeast;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentToughnessEqualsEventValue;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentSharesCreatureTypeWithSource;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentPowerGreaterThanSourcePower;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasGreaterPowerOrToughnessThanSource;
import com.github.laxika.magicalvibes.model.condition.TwoOrMoreCreaturesDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.PreviousActivePlayerCastTwoOrMoreSpellsLastTurn;
import com.github.laxika.magicalvibes.model.condition.TwoOrMoreSpellsCastLastTurn;
import com.github.laxika.magicalvibes.model.condition.VoidCondition;
import com.github.laxika.magicalvibes.model.condition.SourceExploitedTriggeringPermanent;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.condition.SourceWasCastWithEscape;
import com.github.laxika.magicalvibes.model.condition.WaterbendCostPaid;
import com.github.laxika.magicalvibes.model.condition.WayBehind;
import com.github.laxika.magicalvibes.model.condition.WonClash;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.trigger.TriggerJudge;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerDestroysPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RemovalEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalKind;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasUniqueGreatestPowerAmongAllCreatures;
import com.github.laxika.magicalvibes.model.filter.CardHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.room.RoomNameSupport;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * The single evaluation point for every {@link Condition} in the engine.
 *
 * <p>The switch in {@link #isMet} is exhaustive over the sealed {@link Condition} hierarchy —
 * adding a condition without an evaluation is a compile error, never a silent
 * {@code false}. All evaluation contexts (stack resolution, trigger collection, ETB gating,
 * combat triggers, static bonus computation) call this service with a {@link ConditionContext}
 * describing where the values (kicked flag, source zone, x value, …) come from at that site.</p>
 */
@Service
@RequiredArgsConstructor
public class ConditionEvaluationService {

    private static final PermanentIsCreaturePredicate CREATURE_FILTER = new PermanentIsCreaturePredicate();
    private static final PermanentIsArtifactPredicate ARTIFACT_FILTER = new PermanentIsArtifactPredicate();
    private static final Set<CardType> PERMANENT_CARD_TYPES = Set.of(
            CardType.ARTIFACT, CardType.BATTLE, CardType.CREATURE,
            CardType.ENCHANTMENT, CardType.LAND, CardType.PLANESWALKER);
    private static final ThreadLocal<Set<UUID>> COVEN_EVALUATION =
            ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Set<UUID>> SELF_KEYWORD_EVALUATION =
            ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Set<UUID>> HAND_SIZE_EVALUATION =
            ThreadLocal.withInitial(HashSet::new);

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Autowired
    @Lazy
    private TurnCleanupService turnCleanupService;

    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.target.TargetLegalityService targetLegalityService;

    @Autowired
    @Lazy
    private SubjectResolutionService subjectResolutionService;

    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    /**
     * {@code filter} with its amounts read for the resolving entry as the condition is judged ("if that card's mana value
     * is less than or equal to the sacrificed artifact's mana value", {@code CardManaValueAtMostAmountPredicate}); unbound
     * with no resolving entry, where an amount predicate matches nothing.
     */
    private CardPredicate boundCardFilter(GameData gameData, ConditionContext ctx, CardPredicate filter) {
        StackEntry entry = ctx.resolvingEntry();
        return entry == null || amountEvaluationService == null ? filter
                : amountEvaluationService.bindAmounts(gameData, filter,
                AmountContext.forStackEntry(entry, ctx.sourcePermanent()));
    }

    /**
     * An {@link AmountAtLeast}: its amount, and its counted minimum when it has one, read for the resolving entry as the
     * condition is judged; not met with no resolving entry.
     */
    private boolean amountAtLeast(GameData gameData, AmountAtLeast atLeast, ConditionContext ctx) {
        StackEntry entry = ctx.resolvingEntry();
        if (entry == null || amountEvaluationService == null) {
            return false;
        }
        AmountContext amountContext = AmountContext.forStackEntry(entry, ctx.sourcePermanent());
        int minimum = atLeast.minimumAmount() == null ? atLeast.minimum()
                : amountEvaluationService.evaluate(gameData, atLeast.minimumAmount(), amountContext);
        return amountEvaluationService.evaluate(gameData, atLeast.amount(), amountContext) >= minimum;
    }

    /**
     * The least amount a {@link HappenedThisWay} needs: its counted minimum read for the resolving entry as the condition
     * is judged ("sacrifice that many", the entry's event value), else its written one.
     */
    private int minimumOf(GameData gameData, HappenedThisWay happened, ConditionContext ctx) {
        if (happened.minimumAmount() == null) {
            return happened.minimum();
        }
        StackEntry entry = ctx.resolvingEntry();
        return entry == null || amountEvaluationService == null ? happened.minimum()
                : amountEvaluationService.evaluate(gameData, happened.minimumAmount(),
                AmountContext.forStackEntry(entry, ctx.sourcePermanent()));
    }

    /**
     * Evaluates whether the given condition is currently met.
     */
    public boolean isMet(GameData gameData, Condition condition, ConditionContext ctx) {
        return isMet(gameData, condition, ctx, null);
    }

    /** Evaluates a condition with the event value recorded by a triggering event, when present. */
    public boolean isMet(GameData gameData, Condition condition, ConditionContext ctx, int eventValue) {
        return isMet(gameData, condition, ctx, Integer.valueOf(eventValue));
    }

    private boolean isMet(GameData gameData, Condition condition, ConditionContext ctx,
                          Integer eventValue) {
        return switch (condition) {
            case NotCondition c ->
                    !isMet(gameData, c.inner(), ctx, eventValue);
            case AllConditions c ->
                    c.conditions().stream().allMatch(inner -> isMet(gameData, inner, ctx, eventValue));
            case CreatureAttackingController ignored ->
                    ctx.controllerId() != null && creatureAttackingPlayer(gameData, ctx.controllerId());
            case CreatureAttackingAndCreatureBlocking ignored ->
                    creatureAttackingAndCreatureBlocking(gameData);
            case SourceAttacksActivatingPlayer ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null
                        && source.isAttacking()
                        && ctx.controllerId() != null
                        && gameData.playerIds.contains(ctx.controllerId())
                        && ctx.controllerId().equals(source.getAttackTarget());
            }
            case AllOf c ->
                    c.conditions().stream().allMatch(inner -> isMet(gameData, inner, ctx, eventValue));
            case AnyOf c ->
                    c.conditions().stream().anyMatch(inner -> isMet(gameData, inner, ctx, eventValue));
            case AnotherPermanentEnteredLastTurn c ->
                    anotherPermanentEnteredLastTurn(gameData, ctx, c);
            case AnotherPermanentEnteredThisTurn c ->
                    anotherPermanentEnteredThisTurn(gameData, ctx, c);
            case CameUnderControlThisTurn ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                UUID currentController = source == null ? null
                        : gameQueryService.findPermanentController(gameData, source.getId());
                // A source that has left the battlefield is judged by its last-known information.
                yield source != null && source.isSummoningSick()
                        && (ctx.controllerId() == null || currentController == null
                        || ctx.controllerId().equals(currentController));
            }
            case CameUnderControlSinceLastUpkeep ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                UUID currentController = source == null ? null
                        : gameQueryService.findPermanentController(gameData, source.getId());
                // A source that has left the battlefield is judged by its last-known information.
                yield source != null && source.getControllerUpkeepsSinceControlled() <= 1
                        && (ctx.controllerId() == null || currentController == null
                        || ctx.controllerId().equals(currentController));
            }
            case CardDiscardedThisTurn ignored ->
                    ctx.controllerId() != null
                            && ctx.sourceCard() != null
                            && LibraryHistory.discardedAndInGraveyard(gameData.turnHistory(), ctx.controllerId(),
                            ctx.sourceCard().getId());
            case AnOpponentDiscardedCardThisTurn ignored ->
                    ctx.controllerId() != null
                            && gameData.orderedPlayerIds.stream()
                            .anyMatch(playerId -> !playerId.equals(ctx.controllerId())
                                    && LibraryHistory.countDiscarded(gameData.turnHistory(), playerId) > 0);
            case ControllerDiscardedCardThisTurn ignored ->
                    ctx.controllerId() != null
                            && LibraryHistory.countDiscarded(gameData.turnHistory(), ctx.controllerId()) > 0;
            case AnyPlayerDiscardedCardThisTurn ignored ->
                    LibraryHistory.anyDiscarded(gameData.turnHistory());
            case SourceEnteredThisTurn ignored ->
                    sourceEnteredThisTurn(gameData, ctx);
            case SourceEnteredBattlefieldThisTurn ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && sourceEnteredBattlefieldThisTurn(gameData, ctx, source);
            }
            case PlaneswalkedToPlaneThisTurn c ->
                    gameData.planechase != null
                            && gameData.turnNumber == gameData.planechase.planeswalkedToTurn
                            && gameData.planechase.planeswalkedToNamesThisTurn.contains(c.planeName());
            case Metalcraft ignored ->
                    isMetalcraftMet(gameData, ctx);
            case BasicLandTypesAmongControlledLandsAtLeast c ->
                    basicLandTypesAmongControlledLandsAtLeast(gameData, ctx, c.threshold());
            case MaxSpeed ignored ->
                    ctx.controllerId() != null && gameData.playerSpeeds.getOrDefault(ctx.controllerId(), 0) == 4;
            case CoolnessAtLeast c ->
                    ctx.controllerId() != null
                            && gameData.playerCoolness.getOrDefault(ctx.controllerId(), 0) >= c.threshold();
            case Delirium ignored ->
                    isDeliriumMet(gameData, ctx);
            case CardTypesAmongCardsInGraveyardAtLeast c ->
                    cardTypesAmongCardsInGraveyardAtLeast(gameData, ctx, c.threshold());
            case DistinctManaValuesAmongCardsInGraveyardAtLeast c ->
                    distinctManaValuesAmongCardsInGraveyardAtLeast(gameData, ctx, c.threshold());
            case PermanentTypesInGraveyardAtLeast c ->
                    permanentTypesInGraveyardAtLeast(gameData, ctx, c.threshold());
            case DevotionToColorAtLeast c ->
                    devotionToColorAtLeast(gameData, ctx, c);
            case DevotionToColorAtLeastCardsInLibrary c ->
                    devotionToColorAtLeast(gameData, ctx,
                            new DevotionToColorAtLeast(c.color(), countCardsInLibrary(gameData, ctx.controllerId())));
            case DevotionToColorsAtLeast c ->
                    devotionToColorsAtLeast(gameData, ctx, c);
            case Coven ignored ->
                    isCovenMet(gameData, ctx);
            case FullParty ignored ->
                    AmountEvaluationService.partyIsAlwaysFull(gameData, ctx.controllerId(), gameQueryService)
                            || AmountEvaluationService.partySize(gameData, ctx.controllerId(), gameQueryService) == 4;
            case AnotherCreatureDiedThisTurn ignored ->
                    DepartureHistory.creatureDeaths(gameData.turnHistory())
                            .anyMatch(death -> !death.permanent().getId().equals(ctx.targetId()));
            case AnotherCreatureOnBattlefield another -> otherCreatureCount(gameData, ctx) >= another.count();
            case CreatureWithDifferentNameDiedThisTurn c ->
                    DepartureHistory.countCreatureDeaths(gameData.turnHistory(),
                            card -> !card.hasName(c.excludedName())) > 0;
            case Morbid ignored ->
                    gameQueryService.isMorbidMet(gameData);
            case NonZombieCreatureDiedThisTurn ignored ->
                    DepartureHistory.countCreatureDeaths(gameData.turnHistory(),
                            card -> !card.getSubtypes().contains(CardSubtype.ZOMBIE)) > 0;
            case NonSubtypeCreatureDiedUnderYourControlThisTurn c ->
                    DepartureHistory.countCreatureDeathsUnder(gameData.turnHistory(), ctx.controllerId(),
                            card -> !card.getSubtypes().contains(c.excludedSubtype())) > 0;
            case ArtifactOrCreaturePutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    DepartureHistory.deaths(gameData.turnHistory()).map(DepartureHistory::lastKnownCard)
                            .anyMatch(card -> card.hasType(CardType.ARTIFACT) || card.hasType(CardType.CREATURE));
            case EnchantmentPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    ctx.controllerId() != null
                            && DepartureHistory.deaths(gameData.turnHistory())
                            .filter(death -> ctx.controllerId().equals(death.ownerId()))
                            .anyMatch(death -> DepartureHistory.lastKnownCard(death).hasType(CardType.ENCHANTMENT));
            case LandPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    DepartureHistory.deathsUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(death -> DepartureHistory.lastKnownCard(death).hasType(CardType.LAND));
            case PermanentPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    DepartureHistory.deaths(gameData.turnHistory()).findAny().isPresent();
            case CreaturesDiedThisTurnAtLeast c ->
                    DepartureHistory.creatureDeaths(gameData.turnHistory()).count() >= c.minimum();
            case CreatureDiedUnderYourControlThisTurn ignored ->
                    DepartureHistory.creatureDeathsUnder(gameData.turnHistory(), ctx.controllerId())
                            .findAny().isPresent();
            case CreatureOfSubtypeDiedUnderYourControlThisTurn c ->
                    DepartureHistory.countCreatureDeathsUnder(gameData.turnHistory(), ctx.controllerId(),
                            card -> card.getSubtypes().contains(c.subtype())) > 0;
            case CreatureSubtypeDiedUnderYourControlThisTurn c ->
                    DepartureHistory.countCreatureDeathsUnder(gameData.turnHistory(), ctx.controllerId(),
                            card -> card.getSubtypes().contains(c.subtype())) > 0;
            case ModifiedCreatureDiedUnderYourControlThisTurn ignored ->
                    DepartureHistory.creatureDeathsUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(DepartureHistory::wasModified);
            case CreatureLeftBattlefieldUnderYourControlThisTurn ignored ->
                    DepartureHistory.departuresUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(DepartureHistory::wasCreature);
            case CreatureDiedUnderOpponentControlThisTurn ignored ->
                    ctx.controllerId() != null
                            && DepartureHistory.creatureDeaths(gameData.turnHistory())
                            .anyMatch(death -> death.controllerId() != null
                                    && !death.controllerId().equals(ctx.controllerId()));
            case CreatureCardPutIntoYourGraveyardThisTurn ignored ->
                    ctx.controllerId() != null
                            && ZoneMoveHistory.anyArrival(gameData.turnHistory(), ctx.controllerId(), Zone.GRAVEYARD,
                            move -> move.card().hasType(CardType.CREATURE));
            case CreatureCardLeftGraveyardThisTurn ignored ->
                    ctx.controllerId() != null
                            && ZoneMoveHistory.departures(gameData.turnHistory(), ctx.controllerId(), Zone.GRAVEYARD)
                            .anyMatch(move -> !move.isToken() && move.card().hasType(CardType.CREATURE));
            case CreatureCardsPutIntoGraveyardThisTurnAtLeast c ->
                    ZoneMoveHistory.countArrivals(gameData.turnHistory(), null, Zone.GRAVEYARD,
                            move -> move.card().hasType(CardType.CREATURE)) >= c.minimum();
            case CreatureDeathsThisTurnAtLeast c ->
                    (c.scope() == CountScope.CONTROLLER
                            ? DepartureHistory.creatureDeathsUnder(gameData.turnHistory(), ctx.controllerId()).count()
                            : DepartureHistory.creatureDeaths(gameData.turnHistory()).count()) >= c.minimum();
            case Kicked ignored ->
                    ctx.kicked();
            // As an entering permanent's own enters ability judges it, the promise is the permanent's.
            case GiftPromised ignored -> ctx.giftPromised()
                    || ctx.sourcePermanent() != null && ctx.sourcePermanent().isGiftPromised();
            case NotKicked ignored ->
                    !ctx.kicked();
            case BuybackPaid ignored ->
                    ctx.buyback();
            case CasualtyCostPaid ignored ->
                    ctx.casualtyCostPaid();
            case BeholdCostPaid ignored ->
                    ctx.beholdCostPaid();
            case RevealCardFromHandCostPaid ignored -> ctx.revealCardFromHandCostPaid()
                    || ctx.sourcePermanent() != null && ctx.sourcePermanent().isRevealCardFromHandCostPaid();
            case WaterbendCostPaid ignored ->
                    ctx.waterbendCostPaid();
            case TeamworkCostPaid ignored ->
                    ctx.teamworkCostPaid();
            case AllBendingTypesCompletedThisTurn ignored ->
                    KeywordActionHistory.bentEveryWay(gameData.turnHistory(), ctx.controllerId());
            case CollectEvidenceCostPaid ignored ->
                    ctx.collectEvidenceCostPaid();
            case CanBeholdSubtype c ->
                    canBeholdSubtype(gameData, ctx.controllerId(), c.subtype());
            case PutCounterCostPaid ignored ->
                    ctx.putCounterCostPaid();
            case CastForForetellCost ignored ->
                    ctx.castForForetell();
            case CastForAlternateCost ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield ctx.alternateCost() || (source != null && source.isAlternateCost());
            }
            case RepeatedAdditionalCostPaid c ->
                    ctx.repeatedAdditionalCosts().stream().filter(c.manaCost()::equals).count()
                            >= c.minimumPayments();
            case CastForMadnessCost ignored ->
                    ctx.madness();
            case CastForProwlCost ignored ->
                    ctx.prowl();
            case CastUsingWebSlinging ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isCastUsingWebSlinging();
            }
            case Freerunning ignored ->
                    isFreerunningMet(gameData, ctx.controllerId());
            case CastForSpectacleCost ignored ->
                    ctx.spectacle();
            case Overloaded ignored ->
                    ctx.overloaded();
            case Raid ignored ->
                    AttackHistory.attacked(gameData.turnHistory(), ctx.controllerId());
            case ControllerSacrificedPermanentThisTurn ignored ->
                    SacrificeHistory.sacrificedBy(gameData.turnHistory(), ctx.controllerId());
            case ControllerSacrificedNontokenPermanentThisTurn ignored ->
                    SacrificeHistory.sacrificedBy(gameData.turnHistory(), ctx.controllerId(), card -> !card.isToken());
            case ControllerCreatedTokenThisTurn ignored ->
                    EntryHistory.createdToken(gameData.turnHistory(), ctx.controllerId());
            case ControllerControlledPermanentExploredThisTurn ignored ->
                    KeywordActionHistory.controlledPermanentThatExplored(gameData.turnHistory(), ctx.controllerId());
            case ControllerSacrificedPermanentsAtLeastThisTurn c ->
                    ctx.controllerId() != null && SacrificeHistory.countSacrificedBy(
                            gameData.turnHistory(), ctx.controllerId(), card -> true) >= c.minimum();
            case ControllerSacrificedArtifactThisTurn ignored ->
                    SacrificeHistory.sacrificedBy(gameData.turnHistory(), ctx.controllerId(),
                            card -> card.hasType(CardType.ARTIFACT));
            case AttackedWithCreaturesThisTurn c ->
                    ctx.controllerId() != null
                            && AttackHistory.creaturesAttackedWith(gameData.turnHistory(), ctx.controllerId()).size()
                            >= c.minimum();
            case AttackedWithCreaturesOfSubtypeThisTurn c ->
                    ctx.controllerId() != null
                            && AttackHistory.countAttackersDeclaredBy(gameData.turnHistory(), ctx.controllerId(),
                            declared -> declared.getCard().getSubtypes().contains(c.subtype())) >= c.minimum();
            case AttackedWithTokenThisTurn ignored ->
                    AttackHistory.attackedWith(gameData.turnHistory(), ctx.controllerId(),
                            declared -> declared.getCard().isToken());
            case AttackedWithCommanderThisTurn ignored ->
                    AttackHistory.attackedWith(gameData.turnHistory(), ctx.controllerId(),
                            declared -> !gameData.commanderCardsOf(declared).isEmpty());
            case Equipped ignored ->
                    isSourceEquipped(gameData, ctx);
            case EquippedCreatureDidntDealCombatDamageToCreatureThisTurn ignored ->
                    equippedCreatureDidntDealCombatDamageToCreatureThisTurn(gameData, ctx);
            case EquippedCreatureHasAtLeastEquipment c ->
                    equippedCreatureHasAtLeastEquipment(gameData, ctx, c.minimum());
            case SourceHasAtLeastAttachedEquipment c ->
                    countEquipmentAttachedToSource(gameData, ctx) >= c.minimum();
            case Enchanted ignored ->
                    isSourceEnchanted(gameData, ctx);
            case EnchantedByAtLeastAuras c ->
                    countAurasAttachedToSource(gameData, ctx) >= c.minimum();
            case EndStepPlayerDidntCastSpell c ->
                    ctx.targetId() != null
                            && gameData.getSpellsCastThisTurn(ctx.targetId()).stream()
                                    .noneMatch(spell -> c.spellType() == null || spell.hasType(c.spellType()));
            case ExtraTurn ignored -> gameData.currentTurnIsExtraTurn;
            case EventValueAtLeast c ->
                    (eventValue != null ? eventValue : ctx.eventValue()) >= c.minimum();
            case AmountAtLeast c -> amountAtLeast(gameData, c, ctx);
            case FaceDownCreatureEnteredThisTurn ignored ->
                    EntryHistory.faceDownCreatureEnteredUnder(gameData.turnHistory(), ctx.controllerId());
            case FaceDownPermanentEnteredThisTurn ignored ->
                    EntryHistory.faceDownEnteredUnder(gameData.turnHistory(), ctx.controllerId());
            case PermanentTurnedFaceUpThisTurn ignored ->
                    PermanentStatusHistory.permanentTurnedFaceUpUnder(gameData.turnHistory(), ctx.controllerId());
            case GainedLifeThisTurn gainedLife ->
                    ctx.controllerId() != null
                            && gameData.getLifeGainedThisTurn(ctx.controllerId()) >= gainedLife.minimumAmount();
            case ControllerRingLevelAtLeast ringLevel ->
                    ctx.controllerId() != null
                            && gameData.ringLevel(ctx.controllerId()) >= ringLevel.minimumLevel();
            case CommittedCrimeThisTurn ignored ->
                    ctx.controllerId() != null && gameData.hasCommittedCrimeThisTurn(ctx.controllerId());
            case ControlledMountAsCast ignored -> ctx.controlledMountAsCast();
            case ControlledDragonAsCast ignored -> ctx.controlledDragonAsCast()
                    || ctx.sourcePermanent() != null && ctx.sourcePermanent().isControlledDragonAsCast();
            case ControlledCommanderAsCast ignored -> controlsCommander(gameData, ctx);
            case ControllerControlsCommander ignored -> controllerControlsCommander(gameData, ctx);
            case ControllerControlsOwnCommander ignored -> controllerControlsOwnCommander(gameData, ctx);
            case ControlledFaerieAsCast ignored -> ctx.controlledFaerieAsCast();
            case ControlledModifiedCreatureAsCast ignored -> ctx.controlledModifiedCreatureAsCast();
            case GiantWizardOrSpellDealtDamageToTargetThisTurn ignored ->
                    ctx.controllerId() != null
                            && ctx.targetId() != null
                            && DamageHistory.any(gameData.turnHistory(), DamageHistory.toPermanent(ctx.targetId())
                            .and(DamageHistory.byController(ctx.controllerId()))
                            .and(damage -> damage.source().spell() || DamageHistory.bySubtype(CardSubtype.GIANT)
                                    .or(DamageHistory.bySubtype(CardSubtype.WIZARD)).test(damage)));
            case DidntGainLifeThisTurn ignored ->
                    ctx.controllerId() != null && !gameData.hasGainedLifeThisTurn(ctx.controllerId());
            case ControlsPermanent c ->
                    controlsMatchingPermanent(gameData, ctx, c.filter());
            case ControlsVillainWithGreaterManaValueThanTarget ignored ->
                    controlsVillainWithGreaterManaValueThanTarget(gameData, ctx);
            case ControlsAnotherPermanent c ->
                    controlsAnotherMatchingPermanent(gameData, ctx, c.filter());
            case ControlsDistinctPermanentNamesCount c ->
                    countControlledMatchingPermanentNames(gameData, ctx, c.filter()) >= c.minCount();
            case ControlsDistinctUnlockedRoomNamesCount c ->
                    countDistinctUnlockedRoomNames(gameData, ctx.controllerId()) >= c.minCount();
            case ControlsUnlockedRoomDoorsCount c ->
                    countUnlockedRoomDoors(gameData, ctx.controllerId()) >= c.minCount();
            case OpponentControlsPermanent c ->
                    opponentControlsMatchingPermanent(gameData, ctx, c.filter());
            case ChosenPlayerControlsPermanent c ->
                    chosenPlayerControlsMatchingPermanent(gameData, ctx, c.filter());
            case AnyPlayerControlsPermanent c ->
                    anyPlayerControlsMatchingPermanent(gameData, ctx, c.filter());
            case AnyPlayerControlsPermanentCount c ->
                    countMatchingPermanentsOnBattlefield(gameData, ctx, c.filter(), c.excludeSource()) >= c.minCount();
            case AnyPlayerControlsPermanentCountAtMost c ->
                    countMatchingPermanentsOnBattlefield(gameData, ctx, c.filter(), false) <= c.maxCount();
            case AnyPlayerControlsNoPermanent c ->
                    anyPlayerControlsNoMatchingPermanent(gameData, ctx, c.filter());
            case AtLeastPlayersLostGame c ->
                    gameData.playersWhoLostGameThisMatch.stream()
                            .filter(gameData.playerIds::contains)
                            .count() >= c.minimum();
            case ControlsPermanentCount c ->
                    countControlledMatchingPermanents(gameData, ctx, c.filter()) >= c.minCount();
            case ControlsPermanentCountAtMost c ->
                    countControlledMatchingPermanents(gameData, ctx, c.filter()) <= c.maxCount();
            case ControlsCreaturesSharingCreatureType c ->
                    controlsCreaturesSharingCreatureType(gameData, ctx, c.minimum());
            case ControlsPermanentsWithDifferentNames c ->
                    countControlledMatchingPermanentNames(gameData, ctx, c.filter()) >= c.minCount();
            case ControlsPermanentsWithSameName c ->
                    controlsMatchingPermanentsWithSameName(gameData, ctx, c.minCount(), c.filter());
            case ControlledCreatureCounterCountAtLeast c ->
                    controlledCreatureCounterCount(gameData, ctx) >= c.threshold();
            case ControlledPermanentCounterTotalAtLeast c ->
                    controlledPermanentCounterTotal(gameData, ctx, c.counterType(), c.filter()) >= c.threshold();
            case ControlledCreatureCounterKindsAtLeast c ->
                    controlledCreatureCounterKinds(gameData, ctx) >= c.threshold();
            case ControlsOtherPermanentCount c ->
                    countOtherControlledMatchingPermanents(gameData, ctx, c.filter()) >= c.minCount();
            case ControlsOtherThanTriggeringPermanentCount c ->
                    countOtherThanTriggeringControlledMatchingPermanents(gameData, ctx, c.filter()) >= c.minCount();
            case ControlledOtherPermanentsPlusGraveyardCardsAtLeast c ->
                    countOtherControlledMatchingPermanents(gameData, ctx, c.permanentFilter())
                            + countMatchingGraveyardCards(gameData, ctx, c.graveyardFilter()) >= c.threshold();
            case ControlledCreaturesTotalPowerAtLeast c ->
                    controlledCreaturesTotalPower(gameData, ctx) >= c.threshold();
            case ControlledCreaturesTotalToughnessAtLeast c ->
                    controlledCreaturesTotalToughness(gameData, ctx) >= c.threshold();
            case ControlsCreatureWithGreatestPower ignored ->
                    controlsCreatureWithGreatestPower(gameData, ctx);
            case ControlsCreatureWithGreatestToughness ignored ->
                    controlsCreatureWithGreatestToughness(gameData, ctx);
            case ControlsEachCreatureWithGreatestPower ignored ->
                    controlsEachCreatureWithGreatestPower(gameData, ctx);
            case SourceRegeneratedThisTurn ignored ->
                    sourcePermanent(gameData, ctx) != null
                            && sourcePermanent(gameData, ctx).getTimesRegeneratedThisTurn() > 0;
            case NoOtherPermanent c ->
                    noOtherMatchingPermanent(gameData, ctx, c.filter());
            case NoMonarch ignored ->
                    gameData.monarchPlayerId == null;
            case AttachedPermanentControllerControlsNoOther c ->
                    attachedPermanentControllerControlsNoOther(gameData, ctx, c.filter());
            case ControllerHasMoreLifeThanAnOpponent ignored ->
                    controllerHasMoreLifeThanAnOpponent(gameData, ctx.controllerId());
            case ControllerHasCityBlessing ignored ->
                    ctx.controllerId() != null && gameData.playersWithCityBlessing.contains(ctx.controllerId());
            case ControllerHasInitiative ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.initiativePlayerId);
            case ControllerHasEnduringStory ignored ->
                    ctx.controllerId() != null && gameData.playersWithEnduringStory.contains(ctx.controllerId());
            case ControllerHasCompletedDungeon completed ->
                    ctx.controllerId() != null && (completed.dungeon() == null
                            ? gameData.playersWhoCompletedDungeon.contains(ctx.controllerId())
                            : gameData.completedDungeonsByPlayer.getOrDefault(ctx.controllerId(), Set.of())
                            .contains(completed.dungeon()));
            case ControllerHasBoon ignored ->
                    ctx.controllerId() != null && gameData.temporaryGlobalTriggeredAbilities.stream()
                            .anyMatch(delayed -> delayed.boon() && ctx.controllerId().equals(delayed.controllerId()));
            case ControllerHasEmblem ignored ->
                    ctx.controllerId() != null
                            && gameData.emblems.stream()
                            .anyMatch(emblem -> ctx.controllerId().equals(emblem.controllerId()));
            case ControllerLostGameThisMatch ignored ->
                    ctx.controllerId() != null
                            && gameData.playersWhoLostGameThisMatch.contains(ctx.controllerId());
            case ControllerHasMoreCardsInHandThanEachOpponent ignored ->
                    controllerHasMoreCardsInHandThanEachOpponent(gameData, ctx.controllerId());
            case ControllerControlsFewerCreaturesThanEachOpponent ignored ->
                    controllerControlsFewerCreaturesThanEachOpponent(gameData, ctx.controllerId());
            case ControllerHasAtLeastOpponents c ->
                    ctx.controllerId() != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(playerId -> !playerId.equals(ctx.controllerId()))
                            .count() >= c.minimum();
            case AnOpponentHasMoreCardsInHandThanController c ->
                    anOpponentHasMoreCardsInHandThanController(gameData, ctx.controllerId(), c.minimumDifference());
            case AnOpponentHasMoreLifeThanController ignored ->
                    anOpponentHasMoreLifeThanController(gameData, ctx.controllerId());
            case WayBehind ignored -> wayBehind(gameData, ctx.controllerId());
            case TargetPlayerOrControllerHasMoreLifeThanController ignored -> {
                UUID targetPlayerId = ctx.targetId() == null ? null
                        : gameData.playerIds.contains(ctx.targetId()) ? ctx.targetId()
                        : gameQueryService.findPermanentController(gameData, ctx.targetId());
                yield targetPlayerId != null && ctx.controllerId() != null
                        && gameData.getLife(targetPlayerId) > gameData.getLife(ctx.controllerId());
            }
            case ControllerLifeAtLeast c ->
                    ctx.controllerId() != null
                            && gameData.playerLifeTotals.getOrDefault(ctx.controllerId(), 20)
                            >= c.threshold() + (c.relativeToStartingLifeTotal() ? gameData.format.startingLife() : 0);
            case ControllerLifeBelowStartingLife c ->
                    ctx.controllerId() != null
                            && gameData.playerLifeTotals.getOrDefault(ctx.controllerId(), gameData.startingLife())
                            < gameData.startingLife();
            case ControllerLifeAtMost c ->
                    ctx.controllerId() != null
                            && gameData.playerLifeTotals.getOrDefault(ctx.controllerId(), 20)
                            <= (c.halfStartingLife() ? gameData.startingLife() / 2 : c.threshold());
            case ColorsAmongControlledPermanentsAtLeast c ->
                    countColorsAmongControlledPermanents(gameData, ctx) >= c.threshold();
            case CardTypesAmongControlledPermanentsAndGraveyardAtLeast c ->
                    countCardTypesAmongControlledPermanentsAndGraveyard(gameData, ctx) >= c.threshold();
            case ControllerEnergyAtLeast c ->
                    ctx.controllerId() != null
                            && gameData.playerEnergyCounters.getOrDefault(ctx.controllerId(), 0) >= c.threshold();
            case ControllerUnspentManaAtLeast c ->
                    ctx.controllerId() != null
                            && gameData.playerManaPools.getOrDefault(ctx.controllerId(), new ManaPool())
                            .getTotalAllMana() >= c.threshold();
            case AnOpponentLifeAtMost c ->
                    ctx.controllerId() != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(pid -> !pid.equals(ctx.controllerId()))
                            .anyMatch(pid -> gameData.getLife(pid) <= (c.belowHalfStartingLife()
                                    ? (gameData.startingLife() - 1) / 2 : c.threshold()));
            case AnOpponentLifeAtOrBelowHalfStartingLife ignored ->
                    ctx.controllerId() != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(pid -> !pid.equals(ctx.controllerId()))
                            .anyMatch(pid -> gameData.getLife(pid) <= gameData.startingLife() / 2);
            case EachPlayerLifeAtMost c ->
                    gameData.orderedPlayerIds.stream()
                            .allMatch(pid -> gameData.playerLifeTotals.getOrDefault(pid, 20) <= c.threshold());
            case GraveyardCardThreshold c ->
                    countMatchingGraveyardCards(gameData, ctx, c.filter()) >= c.threshold();
            case CardsAboveSelfInGraveyard c ->
                    countCardsAboveSelfInGraveyard(gameData, ctx, c) >= c.threshold();
            case CardDirectlyAboveSelfInGraveyard c ->
                    matchesCardDirectlyAboveSelfInGraveyard(gameData, ctx, c);
            case CardsInLibraryAtLeast c ->
                    countCardsInLibrary(gameData, ctx.controllerId()) >= c.threshold();
            case NoCardsInLibraryMatching c ->
                    countMatchingCardsInLibrary(gameData, ctx.controllerId(), c.filter()) == 0;
            case ControllerHasMoreCardsInLibraryThanTargetPlayer ignored ->
                    ctx.controllerId() != null
                            && ctx.targetId() != null
                            && countCardsInLibrary(gameData, ctx.controllerId())
                            > countCardsInLibrary(gameData, ctx.targetId());
            case StartingDeckAtLeast c ->
                    startingDeckSize(gameData, ctx.controllerId())
                            >= gameData.format.minimumDeckSize() + c.cardsOverMinimum();
            case AnyGraveyardAtLeast c ->
                    anyGraveyardAtLeast(gameData, c.threshold());
            case TotalCreatureCardsInGraveyardsAtLeast c ->
                    totalCreatureCardsInGraveyards(gameData) >= c.threshold();
            case AnyLibraryAtMost c ->
                    anyLibraryAtMost(gameData, c.threshold());
            case AnyPlayerHandAtMost c ->
                    anyPlayerHandAtMost(gameData, c.threshold());
            case CardsInHandAtLeast c ->
                    countCardsInHand(gameData, ctx.controllerId()) >= c.threshold();
            case CardsInHandAtMost c ->
                    countCardsInHand(gameData, ctx.controllerId()) <= c.threshold();
            case CardsInExileAtLeast c ->
                    gameData.exiledCards.size() >= c.threshold();
            case CardsInExileMatchingAtLeast c ->
                    countMatchingCardsInExile(gameData, ctx.controllerId(), c.filter()) >= c.threshold();
            case CardPutIntoExileThisTurn ignored ->
                    ZoneMoveHistory.anyArrival(gameData.turnHistory(), null, Zone.EXILE, move -> true);
            case CardsInHandMatchingAtLeast c ->
                    countMatchingCardsInHand(gameData, ctx.controllerId(), c.filter()) >= c.threshold();
            case CardsInHandGraveyardAndLibraryMatchingAtLeast c ->
                    countMatchingCardsInHandGraveyardAndLibrary(gameData, ctx.controllerId(), c.filter())
                            >= c.threshold();
            case ActivePlayerControlsPermanent c ->
                    activePlayerControlsMatchingPermanent(gameData, ctx, c.filter());
            case ActivePlayerControlsMoreLandsThanEachOtherPlayer ignored ->
                    activePlayerControlsMoreLandsThanEachOtherPlayer(gameData);
            case ControllerControlsMorePermanentsThanEachOtherPlayer c ->
                    controllerControlsMorePermanentsThanEachOtherPlayer(gameData, ctx.controllerId())
                            && (!c.requireDampingRestrictionActive()
                            || ctx.sourcePermanent() != null
                            && !gameData.ignoresEffectOf(ctx.sourcePermanent().getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, ctx.controllerId()));
            case ActivePlayerHandAtLeast c ->
                    countCardsInHand(gameData, gameData.activePlayerId) >= c.threshold();
            case ActivePlayerHandAtMost c ->
                    countCardsInHand(gameData, gameData.activePlayerId) <= c.threshold();
            case ActivePlayerHandEmpty ignored ->
                    countCardsInHand(gameData, gameData.activePlayerId) == 0;
            case NoCardsExiledWithSource ignored ->
                    ctx.sourcePermanentId() != null
                            && gameData.exiledCards.stream()
                                    .noneMatch(e -> e.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()));
            case ExiledCardTypeThreshold c ->
                    countExiledCardTypesWithSource(gameData, ctx) >= c.threshold();
            case ControllerHandEmpty ignored ->
                    countCardsInHand(gameData, ctx.controllerId()) == 0;
            case ControllerHasNoLandCardsInHand ignored ->
                    ctx.controllerId() != null
                            && gameData.playerHands.getOrDefault(ctx.controllerId(), List.of()).stream()
                            .noneMatch(card -> card.hasType(CardType.LAND));
            case ControllerMaximumHandSizeOtherThanSeven ignored ->
                    isMaximumHandSizeOtherThanSeven(gameData, ctx);
            case ControllerOwnsCardInExile ignored ->
                    controllerOwnsCardInExile(gameData, ctx.controllerId());
            case ControllerHadNoCardsInHandAtTurnStart ignored ->
                    ctx.controllerId() != null
                            && gameData.handSizeAtTurnStart.getOrDefault(ctx.controllerId(), -1) == 0;
            case TargetPlayerHandEmpty ignored ->
                    ctx.targetId() != null && countCardsInHand(gameData, ctx.targetId()) == 0;
            case TargetPlayerHasMoreCardsInHandThanController ignored ->
                    ctx.targetId() != null
                            && ctx.controllerId() != null
                            && countCardsInHand(gameData, ctx.targetId())
                            > countCardsInHand(gameData, ctx.controllerId());
            case TargetPlayerControlsPermanent c ->
                    targetPlayerControlsMatchingPermanent(gameData, ctx, c.filter());
            case TargetPlayerControlsMoreCreaturesThanController ignored ->
                    ctx.targetId() != null
                            && ctx.controllerId() != null
                            && gameQueryService.controlsMoreCreaturesThan(
                            gameData, ctx.targetId(), ctx.controllerId());
            case TargetPlayerControlsMoreLandsThanController ignored -> {
                UUID thatPlayerId = thatPlayer(gameData, ctx);
                yield thatPlayerId != null
                        && ctx.controllerId() != null
                        && gameQueryService.controlsMoreLandsThan(gameData, thatPlayerId, ctx.controllerId());
            }
            case TargetPlayerAttackedBySubtypeControllerControlledThisTurn c -> {
                UUID thatPlayerId = thatPlayer(gameData, ctx);
                yield thatPlayerId != null && ctx.controllerId() != null
                        && gameQueryService.wasPlayerAttackedByControlledSubtypeThisTurn(
                        gameData, thatPlayerId, ctx.controllerId(), c.subtype());
            }
            case TargetPlayerAttackedControllerDuringLastTurn ignored ->
                ctx.targetId() != null
                        && ctx.controllerId() != null
                        && gameData.playersWhoAttackedPlayersLastTurn
                        .getOrDefault(ctx.controllerId(), Set.of())
                        .contains(gameData.playerIds.contains(ctx.targetId())
                                ? ctx.targetId()
                                : gameQueryService.findPermanentController(gameData, ctx.targetId()));
            case TargetPlayerIsAfraidOfController ignored ->
                    targetPlayerIsAfraidOfController(gameData, ctx);
            case TargetPlayerTurn ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(gameData.activePlayerId);
            case TargetPlayerMatches c -> {
                UUID judgedPlayerId = judgedPlayer(gameData, ctx);
                yield judgedPlayerId != null && targetLegalityService.matchesPlayerPredicate(
                        gameData, ctx.controllerId(), judgedPlayerId, c.predicate(), ctx.sourcePermanentId(), null,
                        ctx.gainLink());
            }
            case PlayerMatches c -> {
                List<UUID> players = conditionPlayers(gameData, ctx, c.player());
                yield !players.isEmpty() && players.stream().allMatch(playerId ->
                        targetLegalityService.matchesPlayerPredicate(
                                gameData, ctx.controllerId(), playerId, c.filter(), ctx.sourcePermanentId(), null,
                                ctx.gainLink()));
            }
            case PermanentMatches c -> {
                List<Permanent> permanents = conditionPermanents(gameData, ctx, c.permanent());
                yield !permanents.isEmpty() && permanents.stream()
                        .allMatch(permanent -> matchesPermanent(gameData, permanent, c.filter(), ctx));
            }
            case TargetPlayerCouldCastSorcery ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(gameData.activePlayerId)
                            && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                            || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN)
                            && gameData.stack.isEmpty();
            case StackIsEmpty ignored -> gameData.stack.isEmpty();
            case TargetPlayerIsActivePlayer ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(gameData.activePlayerId);
            case TargetPlayerIsController ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(ctx.controllerId());
            case TargetPlayerIs c -> c.playerId() != null && c.playerId().equals(ctx.targetId());
            case TargetPlayerIsChosenPlayer ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield ctx.targetId() != null && source != null
                        && sourceChoices(source, ctx).players().contains(ctx.targetId());
            }
            case TargetPlayerIsActive ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(gameData.activePlayerId);
            case TargetPlayerLifeTotalEquals c ->
                    ctx.targetId() != null && gameData.getLife(ctx.targetId()) == c.lifeTotal();
            case TargetPlayerLifeAtMost c ->
                    ctx.targetId() != null && gameData.getLife(ctx.targetId()) <= c.threshold();
            case TargetPlayerLostLifeThisTurn c ->
                    ctx.targetId() != null
                            && LifeHistory.lifeLost(gameData.turnHistory(), ctx.targetId()) >= c.minimumAmount();
            case TargetPlayerHasRadCounters ignored ->
                    ctx.targetId() != null
                            && gameData.playerRadCounters.getOrDefault(ctx.targetId(), 0) > 0;
            case CastFromZone c ->
                    !ctx.copiedSpell() && c.sourceZone() == ctx.sourceZone()
                            && (c.sourceZone() != Zone.HAND || isCastFromControllersHand(gameData, ctx))
                            && (!c.fromControllersZone() || isCastFromControllersZone(gameData, ctx));
            case EnteredFromZone c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && c.sourceZone() == source.getEnteredFromZone()
                        && (!c.fromControllersZone() || (c.sourceZone() == Zone.LIBRARY
                        ? isOwnedBy(gameData, source.getCard(), ctx.controllerId())
                        : java.util.Objects.equals(ctx.controllerId(),
                        source.getEnteredFromGraveyardOwnerId())));
            }
            case CastNotFromHand ignored ->
                    !ctx.copiedSpell() && ctx.sourceZone() != null
                            && (ctx.sourceZone() != Zone.HAND || isCastFromAnotherPlayersHand(gameData, ctx));
            case NoManaSpentToCast ignored -> {
                Permanent castPermanent = ctx.triggeringPermanentId() == null
                        ? ctx.sourcePermanent()
                        : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield castPermanent == null || !castPermanent.isCast()
                        || castPermanent.getManaSpentToCast() == 0;
            }
            case WasCast wasCastCondition -> {
                if (ctx.copiedSpell()) yield false;
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (wasCastCondition.byController()) {
                    Permanent castPermanent = triggeringPermanent != null
                            ? triggeringPermanent : ctx.sourcePermanent();
                    if (castPermanent == null) {
                        yield ctx.sourceZone() != null && ctx.resolvingEntry() != null
                                && isResolvingSpellsCasterItsController(ctx);
                    }
                    yield castPermanent.isCast()
                            && java.util.Objects.equals(castPermanent.getCastControllerId(), ctx.controllerId());
                }
                yield triggeringPermanent != null
                        ? triggeringPermanent.isCast()
                        : ctx.sourcePermanent() != null
                        ? ctx.sourcePermanent().isCast()
                        : ctx.sourceZone() != null;
            }
            case SourceExploitedTriggeringPermanent ignored ->
                    ctx.sourcePermanentId() != null && ctx.triggeringPermanentId() != null
                            && gameData.exploitedPermanentIdsBySource
                            .getOrDefault(ctx.sourcePermanentId(), java.util.Set.of())
                            .contains(ctx.triggeringPermanentId());
            case SourceWasCastWithEscape ignored ->
                    ctx.sourcePermanent() != null && ctx.sourcePermanent().isEscaped();
            case DidntAttack ignored ->
                    sourceDidntAttackThisTurn(gameData, ctx);
            case EnchantedCreatureDidntAttack ignored ->
                    enchantedCreatureDidntAttackThisTurn(gameData, ctx);
            case EnchantedCreaturePowerAtLeast c ->
                    enchantedCreaturePowerAtLeast(gameData, ctx, c.threshold());
            case EnchantedPermanentMatches c ->
                    enchantedPermanentMatches(gameData, ctx, c.filter());
            case AttacksAlone ignored ->
                    countAttackingCreatures(gameData, ctx.controllerId()) == 1;
            case AttacksPlayerAlone ignored ->
                    attacksPlayerAlone(gameData, ctx);
            case AttackingCreaturesTotalPowerAtLeast c ->
                    totalPowerOfAttackingCreatures(gameData, ctx.controllerId()) >= c.threshold();
            case AttackingCreaturesGreaterThanSourceCounters c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null
                        && countAttackingCreatures(gameData, ctx.controllerId()) > source.getCounterCount(c.counterType());
            }
            case AttackedTargetMatches c -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                yield target != null && matchesPermanent(gameData, target, c.filter(), ctx);
            }
            case AttackedTargetIsOpponent ignored -> {
                UUID attackedId = ctx.targetId();
                if ((attackedId == null || !gameData.playerIds.contains(attackedId))
                        && ctx.triggeringPermanentId() != null) {
                    Permanent attacker = gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                    if (attacker != null && attacker.getAttackTarget() != null) {
                        attackedId = attacker.getAttackTarget();
                    }
                }
                yield attackedId != null && gameData.playerIds.contains(attackedId)
                        && ctx.controllerId() != null && !ctx.controllerId().equals(attackedId);
            }
            case AttackedOpponentHasMoreLifeThanAnotherOpponent ignored -> {
                UUID attackedId = attackedTarget(ctx);
                yield attackedId != null && ctx.controllerId() != null
                        && gameData.playerIds.contains(attackedId)
                        && !attackedId.equals(ctx.controllerId())
                        && gameData.orderedPlayerIds.stream()
                                .filter(playerId -> !playerId.equals(ctx.controllerId())
                                        && !playerId.equals(attackedId))
                                .anyMatch(playerId -> gameData.getLife(attackedId) > gameData.getLife(playerId));
            }
            case AttackedTargetIsMonarch ignored -> {
                UUID attackedId = attackedTarget(ctx);
                yield attackedId != null && gameData.playerIds.contains(attackedId)
                        && attackedId.equals(gameData.monarchPlayerId);
            }
            case AttackedPlayerPoisoned ignored ->
                    attackedPlayerPoisoned(gameData, ctx);
            case AttacksEnchantedPlayer ignored -> attacksEnchantedPlayer(gameData, ctx);
            case AttackingPlayerIsOpponent ignored ->
                    ctx.targetId() != null && gameData.playerIds.contains(ctx.targetId())
                            && ctx.controllerId() != null && !ctx.controllerId().equals(ctx.targetId());
            case ControllerAndEnchantedPlayerAttackEachOther ignored ->
                    controllerAndEnchantedPlayerAttackEachOther(gameData, ctx);
            case TargetPermanentAttackedTargetMatches c -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                Permanent attackedTarget = target == null || target.getAttackTarget() == null
                        ? null : gameQueryService.findPermanentById(gameData, target.getAttackTarget());
                yield attackedTarget != null && matchesPermanent(gameData, attackedTarget, c.filter(), ctx);
            }
            case AllMatchingCreaturesAttack c ->
                    allMatchingCreaturesAttack(gameData, ctx, c.filter());
            case DuringCombat ignored ->
                    gameData.currentStep != null && gameData.currentStep.isCombatPhase();
            case DuringDeclareAttackers ignored ->
                    gameData.currentStep == TurnStep.DECLARE_ATTACKERS;
            case DuringYourUntapStep ignored ->
                    gameData.currentStep == TurnStep.UNTAP
                            && ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId);
            case DuringYourDrawStep ignored ->
                    gameData.currentStep == TurnStep.DRAW
                            && ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId);
            case DuringYourDeclareBlockers ignored ->
                    gameData.currentStep == TurnStep.DECLARE_BLOCKERS
                            && ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId);
            case FirstCombatPhase ignored ->
                    gameData.isFirstCombatPhase();
            case ExactlyAttackers c ->
                    ctx.xValue() == c.attackerCount();
            case MinimumAttackers c ->
                    ctx.xValue() >= c.minimumAttackers();
            case MinimumAttackersThisCombat c ->
                    gameData.declaredAttackerIdsThisCombat.size() >= c.minimumAttackers();
            case MinimumMatchingAttackers c ->
                    countMatchingAttackers(gameData, ctx, c.predicate()) >= c.minimum();
            case OpponentAttacksWithAtLeastCreatures c ->
                    countOpponentAttackersAtControllerOrPlaneswalkers(gameData, ctx, c.includePlaneswalkers())
                            >= c.minimum();
            case OpponentsAttackWithAtLeastCreatures c ->
                    countOpponentAttackingCreatures(gameData, ctx) >= c.minimum();
            case OpponentAttacksPlaneswalker ignored ->
                    opponentAttacksPlaneswalker(gameData, ctx);
            case PlayerAttacksOneOrMoreOfYourOpponents ignored ->
                    playerAttacksOneOrMoreOfYourOpponents(gameData, ctx);
            case AttackersHavePowerOrToughnessEqualToSourceChosenNumber ignored ->
                    attackersHaveSourceChosenNumber(gameData, ctx);
            case PlayerAttacksNotController ignored ->
                    playerAttacksNotController(gameData, ctx);
            case MinimumAttackingCreaturesOfSubtype c ->
                    countAttackingCreaturesOfSubtype(gameData, ctx.controllerId(), c.subtype()) >= c.minimum();
            case HasAttacker c ->
                    hasMatchingAttacker(gameData, ctx, c.predicate());
            case NoPlayerHasCardsInHand ignored ->
                    noPlayerHasCardsInHand(gameData);
            case TotalPermanentCountEven ignored ->
                    totalPermanentCount(gameData) % 2 == 0;
            case AnOpponentHandEmpty ignored ->
                    isAnyOpponentHandEmpty(gameData, ctx.controllerId());
            case NoSpellsCastLastTurn ignored ->
                    noSpellsCastLastTurn(gameData);
            case IsNight ignored ->
                    gameData.dayNight == DayNight.NIGHT;
            case NoCreaturesAttackedThisTurn ignored ->
                    !AttackHistory.anyoneAttacked(gameData.turnHistory());
            case TwoOrMoreSpellsCastLastTurn ignored ->
                    gameData.spellsCastLastTurn.values().stream().anyMatch(count -> count >= 2);
            case PreviousActivePlayerCastTwoOrMoreSpellsLastTurn ignored ->
                    gameData.previousTurnActivePlayerId != null
                            && gameData.spellsCastLastTurn.getOrDefault(gameData.previousTurnActivePlayerId, 0) >= 2;
            case TwoOrMoreCreaturesDiedThisTurn ignored ->
                    DepartureHistory.creatureDeaths(gameData.turnHistory()).count() >= 2;
            case DefendingPlayerControlsPermanent c ->
                    defendingPlayerControlsMatchingPermanent(gameData, ctx, c.filter());
            case DefendingPlayerControlsMoreLandsThanController ignored ->
                    defendingPlayerControlsMoreLandsThanController(gameData, ctx);
            case DefendingPlayerHasMoreCardsInHandThanController ignored ->
                    defendingPlayerHasMoreCardsInHandThanController(gameData, ctx);
            case DefendingPlayerHandAtMost c ->
                    defendingPlayerHandAtMost(gameData, ctx, c.threshold());
            case DefendingPlayerPoisoned ignored ->
                    isDefendingPlayerPoisoned(gameData, defendingPlayer(gameData, ctx));
            case OpponentPoisoned c ->
                    isAnyOpponentPoisoned(gameData, ctx.controllerId(), c.minimumPoisonCounters());
            case OpponentGraveyardAtLeast c ->
                    anyOpponentGraveyardAtLeast(gameData, ctx.controllerId(), c.threshold());
            case OpponentPutThreeOrMoreCardsIntoGraveyardThisTurn ignored ->
                    opponentPutThreeOrMoreCardsIntoGraveyardThisTurn(gameData, ctx);
            case OpponentOwnsCardInExile ignored ->
                    opponentOwnsCardInExile(gameData, ctx.controllerId());
            case OwnsCardInAllZones c -> ownsCardInAllZones(gameData, ctx, c.filter());
            case OpponentSearchedLibraryThisTurn ignored ->
                    ctx.controllerId() != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(playerId -> !playerId.equals(ctx.controllerId()))
                            .anyMatch(playerId -> LibraryHistory.searched(gameData.turnHistory(), playerId));
            case PermanentPutIntoYourHandFromBattlefieldThisTurn ignored ->
                    ctx.controllerId() != null
                            && DepartureHistory.departures(gameData.turnHistory())
                            .anyMatch(departure -> departure.to() == Zone.HAND
                                    && ctx.controllerId().equals(departure.ownerId()));
            case PermanentLeftBattlefieldUnderYourControlThisTurn ignored ->
                    DepartureHistory.departuresUnder(gameData.turnHistory(), ctx.controllerId())
                            .findAny().isPresent();
            case VoteResult c -> voteResult(ctx.resolutionResults().outcome(StepKind.VOTE), c);
            case HappenedThisWay c -> c.died()
                    ? diedThisWay(gameData, ctx, c)
                    : c.shared() != null
                    ? twoCardsShareTypes(gameData, ctx, c)
                    : c.player() != null
                    ? recordedPlayerMatches(ctx, c)
                    : c.kind() == StepKind.REVEAL && c.cardFilter() != null
                    ? revealedCardMatches(gameData, ctx, c)
                    : c.kind() == StepKind.SEARCH && c.cardFilter() != null
                    ? searchedCardMatches(gameData, ctx, c)
                    : c.cardFilter() != null
                    // An exiled permanent is judged as the card it became (Deicide's ruling: the card in exile).
                    ? Stream.concat(ctx.resolutionResults().outcome(c.kind()).objectIds().stream(),
                            ctx.resolutionResults().outcome(c.kind()).movedCards().stream().map(MovedCard::cardId))
                    .map(id -> gameQueryService.findCardById(gameData, id))
                    .anyMatch(card -> card != null && predicateEvaluationService.matchesCardPredicate(
                            card, c.cardFilter(), ctx.sourceCard() == null ? null : ctx.sourceCard().getId(),
                            gameData, gameData.ownerOf(card)))
                    : c.filter() == null
                    ? ctx.resolutionResults().outcome(c.kind()).amount() >= minimumOf(gameData, c, ctx)
                    : ctx.resolutionResults().outcome(c.kind()).objectIds().stream()
                    .map(id -> c.kind() == StepKind.SACRIFICE || c.kind() == StepKind.DESTROY
                            || c.kind() == StepKind.RETURN || c.kind() == StepKind.EXILE
                            ? permanentOrLastKnown(gameData, id) : gameQueryService.findPermanentById(gameData, id))
                    .anyMatch(permanent -> permanent != null && matchesPermanent(gameData, permanent, c.filter(), ctx));
            // The context carries no triggering spell: EffectResolutionService judges it against the resolving entry's.
            // "If it has a single target": the spell or ability the event was about, as the ability triggers (CR 603.4),
            // judged from the ability's controller and source.
            case TriggeringSpellMatches matches -> ctx.triggeringSpell() != null
                    && targetLegalityService.matchesStackEntryPredicate(gameData, ctx.triggeringSpell(),
                    matches.filter(), ctx.controllerId(), ctx.sourcePermanent(), null, null, ctx.gainLink());
            case VoidCondition ignored ->
                    DepartureHistory.nonlandPermanentLeft(gameData.turnHistory()) || gameData.spellWarpedThisTurn();
            case DidntActivateLoyaltyAbilityThisTurn ignored ->
                    ctx.controllerId() != null
                            && !ActivationHistory.activatedBy(gameData.turnHistory(), ctx.controllerId(),
                            ActivationHistory.ability(ActivationHistory::isLoyaltyAbility));
            case DidntPlayLandThisTurn ignored ->
                    ctx.controllerId() != null && gameData.landsPlayedThisTurn(ctx.controllerId()) == 0;
            case ControllerPlayedAtLeastLandsThisTurn c ->
                    ctx.controllerId() != null && gameData.landsPlayedThisTurn(ctx.controllerId()) >= c.minimum();
            case DealtDamageByRedSpellThisTurn ignored ->
                    DamageHistory.lastRedSpellControllerThatDealtDamageTo(gameData.turnHistory(),
                            ctx.controllerId()) != null;
            case OpponentDealtDamageThisTurn c ->
                    wasAnyOpponentDealtDamageThisTurn(gameData, ctx.controllerId(), c.minimumAmount());
            case OpponentDealtCombatDamageThisTurn ignored ->
                    wasAnyOpponentDealtCombatDamageThisTurn(gameData, ctx.controllerId());
            case OpponentPermanentDealtExcessDamageThisTurn ignored ->
                    ctx.controllerId() != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.excess()
                            .and(damage -> damage.recipient().creature() || damage.recipient().planeswalker())
                            .and(damage -> damage.recipient().controllerId() != null
                                    && !ctx.controllerId().equals(damage.recipient().controllerId())));
            case OpponentDealtCombatDamageByLegendaryCreatureThisTurn ignored ->
                    opponentWasDealtCombatDamageByLegendaryCreatureThisTurn(gameData, ctx.controllerId());
            case OpponentDrewAtLeastCardsThisTurn c ->
                    opponentDrewAtLeastCardsThisTurn(gameData, ctx.controllerId(), c.minimum());
            case OpponentGainedLifeThisTurn c ->
                    didAnyOpponentGainLifeThisTurn(gameData, ctx.controllerId(), c.minimumAmount());
            case SelfDealtDamageThisTurn c ->
                    ctx.sourcePermanentId() != null
                            && DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId()))
                            >= c.minimumAmount();
            case SelfDealtDamageToCreatureThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && DamageHistory.any(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId())
                                    .and(DamageHistory.toCreature())
                                    .and(damage -> !damage.toPermanent(ctx.sourcePermanentId())));
            case SourceHasDealtDamage c ->
                    ctx.sourcePermanentId() != null
                            && (c.combatOnly()
                                    ? gameData.permanentsThatHaveDealtCombatDamage
                                    : gameData.permanentsThatHaveDealtDamage)
                                    .contains(ctx.sourcePermanentId());
            case ControllerDealtDamageThisTurn c ->
                    ctx.controllerId() != null
                            && DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPlayer(ctx.controllerId()))
                                    >= Math.max(1, c.minimumAmount());
            case ControllerControlledSourcesDealtDamageThisTurn c ->
                    ctx.controllerId() != null
                            && DamageHistory.sources(gameData.turnHistory(),
                                    DamageHistory.byController(ctx.controllerId())).size()
                                    >= Math.max(1, c.minimumSources());
            case RedSourcesControlledDealtNoncombatDamageThisTurn c ->
                    ctx.controllerId() != null
                            && DamageHistory.sum(gameData.turnHistory(), DamageHistory.noncombat()
                                    .and(DamageHistory.byController(ctx.controllerId()))
                                    .and(DamageHistory.byColor(CardColor.RED))) >= c.minimumAmount();
            case ControllerWasAttackedByPlayerLastTurn ignored ->
                    ctx.controllerId() != null
                            && !gameData.playersWhoAttackedPlayersLastTurn
                                    .getOrDefault(ctx.controllerId(), Set.of()).isEmpty();
            case ControllerWasNotDealtCombatDamageSinceLastTurn ignored ->
                    ctx.controllerId() != null
                            && !gameData.playersDealtCombatDamageLastTurn.contains(ctx.controllerId())
                            && !gameData.playersDealtCombatDamageSinceTheirLastTurn.contains(ctx.controllerId());
            case ControllerWasNotStartingPlayer ignored ->
                    ctx.controllerId() != null
                            && gameData.startingPlayerId != null
                            && !ctx.controllerId().equals(gameData.startingPlayerId);
            case ControllerDealtDamageByAtLeastCreaturesThisTurn c ->
                    countCreatureDamageSourcesToPlayer(gameData, ctx.controllerId())
                            >= Math.max(1, c.minimumCreatures());
            case ControllerDrewAtLeastCardsThisTurn c ->
                    ctx.controllerId() != null
                            && LibraryHistory.cardsDrawn(gameData.turnHistory(), ctx.controllerId()) >= c.minimum();
            case ControllerDrewAtLeastCardsLastTurn c ->
                    ctx.controllerId() != null
                            && gameData.cardsDrawnLastTurn.getOrDefault(ctx.controllerId(), 0) >= c.minimum();
            case ControllerSacrificedPermanentSubtypeAtLeastThisTurn c ->
                    ctx.controllerId() != null && SacrificeHistory.countSacrificedBy(gameData.turnHistory(),
                            ctx.controllerId(), card -> card.getSubtypes().contains(c.subtype())) >= c.minimum();
            case ControllerSurveiledThisTurn ignored ->
                    ctx.controllerId() != null
                            && LibraryHistory.surveilled(gameData.turnHistory(), ctx.controllerId());
            case ControllerScriedThisTurn ignored ->
                    ctx.controllerId() != null
                            && LibraryHistory.scried(gameData.turnHistory(), ctx.controllerId());
            case SelfDealtDamageToOpponentThisTurn ignored ->
                    sourceDealtDamageToOpponentThisTurn(gameData, ctx);
            case SourceDealtDamageToTargetPlayerThisTurn c -> {
                UUID thatPlayerId = thatPlayer(gameData, ctx);
                yield thatPlayerId != null && ctx.sourcePermanentId() != null
                        && DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId())
                                .and(DamageHistory.toPlayer(thatPlayerId))) >= c.minimum();
            }
            case SourceKeepsPermanentPhasedOut ignored ->
                    ctx.sourcePermanentId() != null
                            && !gameData.permanentsPhasedOutBySource
                            .getOrDefault(ctx.sourcePermanentId(), Set.of()).isEmpty();
            case SelfWasDealtDamageThisTurn c ->
                    ctx.sourcePermanentId() != null
                            && DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPermanent(ctx.sourcePermanentId()))
                            >= Math.max(1, c.minimumAmount());
            case SourceDamagedCreatureDiedThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && !DamageHistory.damagedCreatureDeaths(gameData.turnHistory(),
                                    DamageHistory.by(ctx.sourcePermanentId())).isEmpty();
            case OpponentLostLifeThisTurn c ->
                    didAnyOpponentLoseLifeThisTurn(gameData, ctx.controllerId(), c.minimumAmount());
            case AnyPlayerLostLifeThisTurn c ->
                    didAnyPlayerLoseLifeThisTurn(gameData, c.minimumAmount());
            case AnyPlayerDealtCombatDamageAtLeastThisTurn c ->
                    didAnyPlayerReceiveCombatDamageAtLeast(gameData, c.minimumAmount());
            case AnyPlayerDealtCombatDamageBySubtypeThisTurn c ->
                    didAnyPlayerReceiveCombatDamageBySubtype(gameData, c.subtype());
            case OpponentDealtNoncombatDamageLastTurn ignored ->
                    wasAnyOpponentDealtNoncombatDamage(gameData.noncombatDamageDealtToPlayersLastTurn, gameData, ctx.controllerId());
            case OpponentDealtNoncombatDamageThisTurn ignored ->
                    ctx.controllerId() != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.noncombat()
                            .and(DamageHistory.toPlayerOtherThan(ctx.controllerId())));
            case OpponentLostLifeLastTurn ignored ->
                    didAnyOpponentLoseLifeLastTurn(gameData, ctx.controllerId());
            case ControllerDidntLoseLifeThisTurn ignored ->
                    ctx.controllerId() != null
                            && LifeHistory.lifeLost(gameData.turnHistory(), ctx.controllerId()) <= 0;
            case ControllerLostLifeThisTurn c ->
                    ctx.controllerId() != null
                            && LifeHistory.lifeLost(gameData.turnHistory(), ctx.controllerId())
                            >= Math.max(1, c.minimumAmount());
            case ControllerLostLifeLastTurn ignored ->
                    ctx.controllerId() != null
                            && gameData.lifeLostLastTurn.getOrDefault(ctx.controllerId(), 0) > 0;
            case ActivationCount c ->
                    activationCountThisTurn(gameData, ctx, c.abilityIndex()) >= c.threshold();
            // Exact equality: "if this is the Nth time this ability has resolved this turn"
            // fires on the exact n-th resolution and never on a later one.
            case NthAbilityResolutionThisTurn c ->
                    ctx.sourcePermanentId() != null && AbilityResolutionHistory.countedResolutions(
                            gameData.turnHistory(), ctx.sourcePermanentId()) == c.n();
            case PermanentEnteredThisTurn c ->
                    countPermanentsEnteredThisTurn(gameData, ctx, c) >= c.minCount();
            case PutCounterOnCreatureThisTurn ignored ->
                    CounterHistory.putCountersOnCreature(gameData.turnHistory(), ctx.controllerId());
            case PutCounterOnSourceThisTurn c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && (c.byAnyPlayer()
                        ? CounterHistory.countersPutOn(gameData.turnHistory(), source.getId())
                        : CounterHistory.putCountersOn(gameData.turnHistory(), ctx.controllerId(), source.getId()));
            }
            case PlusOnePlusOneCounterPutOnCreatureThisTurn ignored ->
                    CounterHistory.putPlusOneCountersOnCreature(gameData.turnHistory(), ctx.controllerId());
            case PlusOnePlusOneCounterPutOnControlledPermanentThisTurn ignored ->
                    CounterHistory.plusOneCountersPutOnPermanentOf(gameData.turnHistory(), ctx.controllerId());
            case OilCounterEventThisTurn ignored ->
                    CounterHistory.oilCountersRemovedFromPermanentOf(gameData.turnHistory(), ctx.controllerId())
                            || DepartureHistory.deaths(gameData.turnHistory())
                            .anyMatch(death -> death.permanent().getCounterCount(CounterType.OIL) > 0);
            case ControllerCastAnotherSpellThisTurn c ->
                    ctx.controllerId() != null && gameQueryService.hasControllerCastAnotherSpellThisTurn(
                            gameData, ctx.controllerId(), ctx.sourceCard(), c.filter());
            case ControllerCastSpellFromGraveyardOrActivatedGraveyardAbilityThisTurn ignored ->
                    ctx.controllerId() != null
                            && (gameData.getSpellsCastThisTurnCount(ctx.controllerId(), Zone.GRAVEYARD) > 0
                            || ActivationHistory.activatedBy(gameData.turnHistory(), ctx.controllerId(),
                            ActivationHistory.ofGraveyardCard()));
            case ControllerCastFourOrMoreSpellsThisTurn c ->
                    ctx.controllerId() != null && gameQueryService.hasControllerCastFourOrMoreSpellsThisTurn(
                            gameData, ctx.controllerId(), c.filter());
            case ControllerCycledCardNamedAtLeastThisGame c ->
                    ctx.controllerId() != null
                            && gameData.getCardsCycledThisGameByNameCount(ctx.controllerId(), c.cardName()) >= c.minimum();
            case ControllerCycledAtLeastCardsThisTurn c ->
                    ctx.controllerId() != null
                            && LibraryHistory.countCycled(gameData.turnHistory(), ctx.controllerId()) >= c.minimum();
            case ControllerCastSpellThisTurn c ->
                    ctx.controllerId() != null && gameQueryService.hasControllerCastAnotherSpellThisTurn(
                            gameData, ctx.controllerId(), null, c.filter(), c.fromHandOnly());
            case ControllerHasNotCastSpellThisGame ignored ->
                    ctx.controllerId() != null && gameData.getSpellsCastThisGameCount(ctx.controllerId()) == 0;
            case SourceWasSecondSpellCastThisTurn ignored ->
                    ctx.controllerId() != null
                            && ctx.sourceCard() != null
                            && gameData.getSpellsCastThisTurn(ctx.controllerId()).size() > 1
                            && ctx.sourceCard().getId().equals(
                            gameData.getSpellsCastThisTurn(ctx.controllerId()).get(1).getId());
            case ControllerCastTwoOrMoreSpellsThisTurn c ->
                    ctx.controllerId() != null && gameQueryService.hasControllerCastTwoOrMoreSpellsThisTurn(
                            gameData, ctx.controllerId(), c.filter());
            case ControllerCastThreeOrMoreSpellsThisTurn c ->
                    ctx.controllerId() != null && gameQueryService.hasControllerCastThreeOrMoreSpellsThisTurn(
                            gameData, ctx.controllerId(), c.filter());
            case ControllerCreatureSpellCounteredByOpponentThisTurn ignored ->
                    StackHistory.creatureSpellCounteredByOpponent(gameData.turnHistory(), ctx.controllerId());
            case ControllerDidntPlayCardFromExileThisTurn ignored ->
                    ctx.controllerId() != null
                            && !CastHistory.playedCardFromExile(gameData.turnHistory(), ctx.controllerId());
            case ControllerControlsMoreLandsThanOpponent ignored -> {
                UUID otherPlayerId = combatOpponent(gameData, ctx);
                yield otherPlayerId != null
                        && gameQueryService.controlsMoreLandsThan(gameData, ctx.controllerId(), otherPlayerId);
            }
            case ControllerControlsPrimeNumberOfLands ignored ->
                    isPrime((int) countControlledMatchingPermanents(
                            gameData, ctx, new PermanentIsLandPredicate()));
            case OpponentCastSpellThisTurn c ->
                    opponentCastMatchingSpellThisTurn(gameData, ctx, c.filter());
            case OpponentCastTwoOrMoreSpellsThisTurn ignored ->
                    opponentCastTwoOrMoreSpellsThisTurn(gameData, ctx);
            case OpponentCastThreeOrMoreSpellsThisTurn ignored ->
                    opponentCastThreeOrMoreSpellsThisTurn(gameData, ctx);
            case OpponentPermanentEnteredThisTurn c ->
                    opponentPermanentEnteredThisTurn(gameData, ctx, c);
            case NoncreaturePermanentDestroyedByOpponentThisTurn ignored ->
                    DepartureHistory.departuresUnder(gameData.turnHistory(), ctx.controllerId())
                            .anyMatch(departure -> departure.cause() == ZoneChangeCause.DESTROY
                                    && !DepartureHistory.wasCreature(departure)
                                    && departure.causeControllerId() != null
                                    && !departure.causeControllerId().equals(ctx.controllerId()));
            // "If at least N mana (from creatures) was spent to cast it": what the triggering spell recorded as it became
            // cast, the same as the ability triggers and as it resolves, once the spell has left the stack too.
            case SpellManaSpentAtLeast c ->
                    ctx.triggeringSpell() != null && ctx.triggeringSpell().manaSpentToCastThisSpell() >= c.minMana();
            case SpellCreatureManaSpentAtLeast c ->
                    ctx.triggeringSpell() != null
                            && ctx.triggeringSpell().creatureManaSpentToCastThisSpell() >= c.minMana();
            case SpellManaValueEqualsSourceCounters c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                int counterCount = source == null
                        ? -1
                        : c.counterType() == CounterType.ANY
                                ? source.getCounters().values().stream().mapToInt(Integer::intValue).sum()
                                : source.getCounterCount(c.counterType());
                int spellManaValue = eventValue != null ? eventValue : ctx.eventValue();
                yield source != null && spellManaValue == counterCount + c.offset();
            }
            case SpellManaSpentGreaterThanSourcePower ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && ctx.triggeringSpell() != null
                        && ctx.triggeringSpell().manaSpentToCastThisSpell()
                        > gameQueryService.getEffectivePower(gameData, source);
            }
            case SpellManaSpentGreaterThanSourceToughness ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && ctx.triggeringSpell() != null
                        && ctx.triggeringSpell().manaSpentToCastThisSpell()
                        > gameQueryService.getEffectiveToughness(gameData, source);
            }
            case SpellXAtLeast c ->
                    ctx.xValue() >= c.minX();
            case TargetManaValueAtMostControllerGraveyardCount ignored ->
                    targetManaValueAtMostControllerGraveyardCount(gameData, ctx);
            case TargetGraveyardCardManaValueAtMost c ->
                    targetGraveyardCardManaValueAtMost(gameData, ctx, c.maxManaValue());
            case TargetGraveyardCardManaValueAtLeast c ->
                    targetGraveyardCardManaValueAtLeast(gameData, ctx, c.minManaValue());
            case TargetGraveyardCardMatches c -> targetGraveyardCardMatches(gameData, ctx, c);
            case TargetGraveyardCardManaValueEqualsStepAmount c ->
                    targetGraveyardCardManaValueEqualsStepAmount(gameData, ctx, c.kind());
            case ColorSpentToCast c ->
                    manaSpentOnCast(gameData, ctx).ofColor(c.color()) >= c.minimumAmount();
            case SnowManaSpentToCast ignored ->
                    manaSpentOnCast(gameData, ctx).snow() > 0;
            case TreasureManaSpentToCast ignored ->
                    manaSpentOnCast(gameData, ctx).treasure() > 0;
            case TreasureManaSpentToActivate ignored ->
                    ctx.treasureManaSpentToActivate();
            case CastDuringMainPhase ignored ->
                    ctx.castDuringMainPhase() && isResolvingSpellsCasterItsController(ctx);
            case ControllerTurn ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.activePlayerId);
            case ControllerIsMonarch ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.monarchPlayerId);
            case ControllerWasMonarchAtTurnStart ignored ->
                    gameData.wasMonarchAtTurnStart(ctx.controllerId());
            case ControllerIsStartingPlayer ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.startingPlayerId);
            case ControllerIsNotStartingPlayer ignored ->
                    ctx.controllerId() != null && gameData.startingPlayerId != null
                            && !ctx.controllerId().equals(gameData.startingPlayerId);
            case ControllerMainPhase ignored ->
                    ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId)
                            && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                            || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN);
            case OpponentEndStep ignored ->
                    ctx.controllerId() != null
                            && !ctx.controllerId().equals(gameData.activePlayerId)
                            && gameData.currentStep == TurnStep.END_STEP;
            case ControllerEndStep ignored ->
                    ctx.controllerId() != null
                            && ctx.controllerId().equals(gameData.activePlayerId)
                            && gameData.currentStep == TurnStep.END_STEP;
            case ControllerOwnTurnCountAtMost c ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.activePlayerId)
                            && gameData.turnsTakenByPlayer.getOrDefault(ctx.controllerId(), 0) <= c.maxTurns();
            case ControllerPlayedOrCastFromOutsideHandThisTurn ignored ->
                    CastHistory.playedOrCastFromOutsideHand(gameData.turnHistory(), ctx.controllerId());
            case NotControllerTurn ignored ->
                    ctx.controllerId() != null && !ctx.controllerId().equals(gameData.activePlayerId);
            case TargetPermanentMatches c -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                if (target == null && ctx.targetId() != null) {
                    // Last known information: "if it was a token" after the target already left (CR 608.2h).
                    target = lastKnownPermanent(gameData, ctx.targetId());
                    if (target != null && target.getLastKnownCard() == null
                            && c.filter() instanceof PermanentHasSupertypePredicate supertypePredicate
                            && target.getLastKnownSupertypes() != null) {
                        yield target.getLastKnownSupertypes().contains(supertypePredicate.supertype());
                    }
                }
                yield target != null && matchesPermanent(gameData, target, c.filter(), ctx);
            }
            case TargetPermanentManaValueEqualsControllerUnspentMana ignored -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                var manaPool = ctx.controllerId() == null
                        ? null
                        : gameData.playerManaPools.get(ctx.controllerId());
                yield target != null && manaPool != null
                        && gameQueryService.getPermanentManaValue(gameData, target) == manaPool.getTotalAllMana();
            }
            case TargetPermanentManaValueAtMostColorsSpent ignored -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                yield target != null
                        && gameQueryService.getPermanentManaValue(gameData, target)
                        <= manaSpentOnCast(gameData, ctx).colorCount();
            }
            case TargetToughnessAtMostControllerGraveyardCount ignored ->
                    targetToughnessAtMostControllerGraveyardCount(gameData, ctx);
            case TargetSpellCanBeCountered ignored -> {
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = ctx.targetId() == null ? null
                        : gameData.stack.stream()
                                .filter(se -> se.isIdentifiedBy(ctx.targetId()))
                                .findFirst().orElse(null);
                yield targetSpell != null
                        && !gameQueryService.isUncounterable(gameData, targetSpell.getCard())
                        && !(ctx.sourceCard() != null && gameQueryService.isProtectedFromCounterBySourceCard(
                                gameData, targetSpell.getControllerId(), ctx.sourceCard()))
                        && !gameQueryService.controlsCounterExileReplacement(gameData, ctx.controllerId());
            }
            case TargetSpellManaSpentLessThanManaValue ignored -> {
                if (ctx.targetId() == null) {
                    yield false;
                }
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameData.stack.stream()
                        .filter(se -> se.isIdentifiedBy(ctx.targetId()))
                        .findFirst().orElse(null);
                if (targetSpell != null) {
                    yield targetSpell.getManaSpentToCast() < gameData.spellManaValueOf(targetSpell);
                }
                GameData.CounteredSpellManaCost countered = gameData.counteredSpellManaCosts.get(ctx.targetId());
                yield countered != null && countered.manaSpent() < countered.manaValue();
            }
            case TargetSpellManaValueAtMostGreatestControlledPermanentManaValue ignored ->
                    targetSpellManaValueAtMostGreatestControlledPermanentManaValue(gameData, ctx);
            case ControllerControlsMoreCreaturesThanTargetSpellController ignored ->
                    controllerControlsMoreCreaturesThanTargetSpellController(gameData, ctx);
            case TargetSpellMatches c -> {
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = ctx.targetId() == null ? null
                        : gameData.stack.stream()
                                .filter(se -> se.isIdentifiedBy(ctx.targetId()))
                                .findFirst().orElse(null);
                if (targetSpell == null) {
                    // A spell countered earlier in this resolution is judged by the card it left behind, as
                    // "counter target spell. If it was ..." reads it after the counter has removed it.
                    Card lastKnown = ctx.targetId() == null ? null
                            : gameQueryService.findCardById(gameData, ctx.targetId());
                    GameData.CounteredSpellManaCost countered = ctx.targetId() == null ? null
                            : gameData.counteredSpellManaCosts.get(ctx.targetId());
                    if ((lastKnown != null || countered != null)
                            && c.filter() instanceof com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate maxValue) {
                        // Its mana value as it last was on the stack: X as chosen, 0 for a face-down one, which is
                        // known by its stack id alone (CR 608.2h).
                        int manaValue = countered != null ? countered.manaValue() : gameData.manaValueOf(lastKnown);
                        yield manaValue <= maxValue.maxManaValue();
                    }
                    if (lastKnown == null || !(c.filter() instanceof StackEntrySubtypeInPredicate subtypeIn)) {
                        yield false;
                    }
                    yield lastKnown.getSubtypes().stream().anyMatch(subtypeIn.subtypes()::contains);
                }
                targetSpell = CastingPermissionService.spellAsEffectsSeeIt(targetSpell);
                if (c.filter() instanceof com.github.laxika.magicalvibes.model.filter.StackEntrySharesNameWithCardExiledWithSourcePredicate) {
                    // A card paid from exile is no longer linked to its source; the cost snapshot survives it.
                    yield ctx.triggeringCard() != null
                            && CardNames.share(ctx.triggeringCard(), targetSpell.getCard());
                }
                if (c.filter() instanceof StackEntryColorInPredicate colorIn) {
                    yield gameQueryService.getEffectiveCardColors(gameData, targetSpell.getCard()).stream()
                            .anyMatch(colorIn.colors()::contains);
                }
                yield predicateEvaluationService.matchesStackEntryPredicate(targetSpell, c.filter(), null, gameData,
                        null, ctx.xValue());
            }
            case TargetSpellNoManaSpentToCast ignored -> {
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameQueryService
                        .findStackEntryByCardId(gameData, ctx.targetId());
                yield targetSpell != null && targetSpell.getManaSpentToCast() == 0;
            }
            case TargetSpellWouldDestroyLandYouControl ignored ->
                    targetSpellWouldDestroyLandYouControl(gameData, ctx);
            case TargetSpellSharesColorWithControlledCreature ignored ->
                    targetSpellSharesColorWithControlledCreature(gameData, ctx);
            case SourceMatchesPermanentPredicate c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && matchesPermanent(gameData, source, c.predicate(), ctx);
            }
            case SourceHasSubtype c ->
                    sourceHasSubtype(gameData, ctx, c.subtype());
            case SourceWasCrewedBySubtypeThisTurn c ->
                    sourceWasCrewedBySubtypeThisTurn(gameData, ctx, c.subtype());
            case SourceHasColor c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && gameQueryService.getEffectiveColors(gameData, source).contains(c.color());
            }
            case SourceHasChosenMode c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && sourceChoices(source, ctx).modes().contains(c.mode());
            }
            case SelfHasKeyword c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && selfHasKeyword(gameData, source, c.keyword());
            }
            case SourceCardInCommandZone ignored ->
                    isSourceCardInCommandZone(gameData, ctx);
            case SourceCardOnBattlefield ignored ->
                    isSourceCardOnBattlefield(gameData, ctx);
            case SourceCardInGraveyard c ->
                    isSourceCardInGraveyard(gameData, ctx, c.controllersOnly())
                            && (ctx.sourceGraveyardEntryVersion() < 0
                            || gameData.graveyardEntryVersion(sourceObjectCard(ctx).getId())
                            == ctx.sourceGraveyardEntryVersion());
            case SourceCardInExile ignored ->
                    isSourceCardInExile(gameData, ctx);
            case CardsStillInZone c -> cardsStillInZone(gameData, ctx, c);
            case TriggeringCardInExile ignored -> ctx.triggeringCard() != null
                    && gameData.findExiledCard(ctx.triggeringCard().getId()) != null;
            case SourceCardInExileWithCounter c -> ctx.sourceCard() != null
                    && gameData.exiledCardHasCounter(ctx.sourceCard().getId(), c.kind())
                    && gameData.findExiledCard(ctx.sourceCard().getId()) != null;
            case SourceCardToughnessAtLeast c ->
                    sourceCardToughnessAtLeast(gameData, ctx, c.threshold());
            case SourceCardSuspended ignored ->
                    isSourceCardSuspended(gameData, ctx);
            case SourceAttackedOrBlockedThisCombat ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && (source.isAttackedThisCombat() || source.isBlockedThisCombat());
            }
            case SourceAttackedOrBlockedThisTurn ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && (source.isAttackedThisTurn() || source.isBlockedThisTurn());
            }
            case SourceAttackedThisTurn ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isAttackedThisTurn();
            }
            case SourceAttackedDuringControllersLastTurn ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.attackedDuringLastTurnOf(
                        gameQueryService.findPermanentController(gameData, source.getId()));
            }
            case SourceIsPaired ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.getPairedWithId() != null;
            }
            case SourcePairedWithSoulboundCreature ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                Permanent partner = source == null || source.getPairedWithId() == null
                        ? null
                        : gameQueryService.findPermanentById(gameData, source.getPairedWithId());
                yield partner != null && gameQueryService.hasKeyword(gameData, partner, Keyword.SOULBOND);
            }
            case SourceIsRingBearer ignored ->
                    ctx.controllerId() != null
                            && ctx.sourcePermanentId() != null
                            && ctx.sourcePermanentId().equals(gameData.ringBearerId(ctx.controllerId()));
            case SourceCanSoulbond ignored ->
                    canSoulbond(gameData, ctx);
            case SourceIsRenowned ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isRenowned();
            }
            case SourceIsSuspected ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isSuspected();
            }
            case SourceIsPrepared ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isPrepared();
            }
            case SourceIsMonstrous ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isMonstrous();
            }
            case SourceIsMotivated ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && ctx.controllerId() != null && ctx.controllerId().equals(source.getMotivatedByPlayerId());
            }
            case SourceIsHarnessed ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isHarnessed();
            }
            case SourceIsSaddled ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isSaddled();
            }
            case SourceIsSolved ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isSolved();
            }
            case SourceCounterThreshold c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                int counterCount = source == null
                        ? -1
                        : c.counterType() == CounterType.LEVEL
                                && source.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                                .flatMap(ability -> ability.getEffects().stream())
                                .anyMatch(com.github.laxika.magicalvibes.model.effect.ClassLevelUpEffect.class::isInstance)
                                ? source.getClassLevel() - 1
                        : c.counterType() == CounterType.ANY
                                ? source.getCounters().values().stream().mapToInt(Integer::intValue).sum()
                                : source.getCounterCount(c.counterType());
                yield counterCount >= c.threshold();
            }
            case SourceClassLevelAtLeast c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.getClassLevel() >= c.level();
            }
            case SourceIntensityThreshold c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null
                        ? gameData.getCardIntensity(source.getCard()) >= c.threshold()
                        : ctx.sourceCard() != null
                                && gameData.getCardIntensity(ctx.sourceCard()) >= c.threshold();
            }
            case SourceExiledCardsThreshold c ->
                    ctx.sourcePermanentId() != null
                            && gameData.exiledCards.stream()
                                    .filter(e -> e.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()))
                                    .filter(e -> !e.card().isToken())
                                    .count() >= c.threshold();
            case SourceExiledCardsMatchingAtLeast c ->
                    sourceExiledCardsMatchingAtLeast(gameData, ctx, c.threshold(), c.filter());
            case SourceExiledDifferentManaValuesThreshold c ->
                    ctx.sourcePermanentId() != null
                            && gameData.exiledCards.stream()
                                    .filter(e -> e.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()))
                                    .filter(e -> !e.card().isToken())
                                    .map(e -> gameData.manaValueOf(e.card()))
                                    .distinct()
                                    .count() >= c.threshold();
            case TriggeringPermanentPowerGreaterThanSourcePower ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                if (source == null || ctx.triggeringPermanentPowerAtTrigger() == null) {
                    yield false;
                }
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                int triggeringPower = triggeringPermanent == null
                        ? ctx.triggeringPermanentPowerAtTrigger()
                        : gameQueryService.getEffectivePower(gameData, triggeringPermanent);
                yield triggeringPower > gameQueryService.getEffectivePower(gameData, source);
            }
            case TriggeringPermanentHasGreaterPowerOrToughnessThanSource ignored ->
                    triggeringPermanentHasGreaterPowerOrToughnessThanSource(gameData, ctx);
            case TriggeringPermanentHasUniqueGreatestPowerAmongAllCreatures ignored -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (triggeringPermanent == null && ctx.triggeringPermanentId() != null
                        && ctx.sourcePermanent() != null
                        && ctx.triggeringPermanentId().equals(ctx.sourcePermanentId())) {
                    triggeringPermanent = ctx.sourcePermanent();
                }
                if (triggeringPermanent == null) {
                    if (ctx.triggeringPermanentId() == null || ctx.triggeringPermanentPowerAtTrigger() == null) {
                        yield false;
                    }
                    // The creature already left the battlefield: its last known power is compared with
                    // every creature that remains (CR 608.2h).
                    final int lastKnownPower = ctx.triggeringPermanentPowerAtTrigger();
                    yield gameData.playerBattlefields.values().stream()
                            .flatMap(List::stream)
                            .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                            .allMatch(permanent -> lastKnownPower > gameQueryService.getEffectivePower(gameData, permanent));
                }
                int triggeringPower = gameQueryService.findPermanentById(gameData, triggeringPermanent.getId()) != null
                        ? gameQueryService.getEffectivePower(gameData, triggeringPermanent)
                        : ctx.triggeringPermanentPowerAtTrigger() != null
                        ? ctx.triggeringPermanentPowerAtTrigger()
                        : gameQueryService.ownPower(gameData, triggeringPermanent);
                yield gameQueryService.hasUniqueGreatestPowerAmongAllCreatures(
                        gameData, triggeringPermanent, triggeringPower);
            }
            case TriggeringPermanentMatches c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (triggeringPermanent == null && ctx.triggeringPermanentId() != null) {
                    // The permanent left the battlefield: use its last known information (CR 608.2h).
                    triggeringPermanent = gameData.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(ctx.triggeringPermanentId()))
                            .findFirst().orElse(null);
                }
                if (triggeringPermanent == null && ctx.triggeringPermanentId() == null
                        && ctx.resolvingEntry() != null) {
                    // A delayed ability about a permanent that left ("when that creature dies, if it has an egg counter
                    // on it") records that permanent only as it last existed on the battlefield (CR 603.4, 603.10a).
                    triggeringPermanent = ctx.resolvingEntry().getTriggeringPermanentSnapshot();
                }
                yield triggeringPermanent != null && matchesPermanent(gameData, triggeringPermanent, c.filter(), ctx);
            }
            case TriggeringPermanentHasKeyword c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (triggeringPermanent == null && ctx.triggeringPermanentId() != null) {
                    // The permanent left the battlefield: use its last known information (CR 608.2h).
                    Permanent lastKnown = gameData.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(ctx.triggeringPermanentId()))
                            .findFirst().orElse(null);
                    if (lastKnown != null) {
                        // Its keywords as it last existed: the floating grants still on its id as well as its own
                        // printed and counter keywords, unless an effect had removed them.
                        yield gameQueryService.hasKeyword(gameData, lastKnown, c.keyword())
                                || (lastKnown.hasKeyword(c.keyword()) && !gameQueryService
                                        .computeStaticBonus(gameData, lastKnown).removedKeywords().contains(c.keyword()));
                    }
                }
                yield triggeringPermanent != null
                        ? gameQueryService.hasKeyword(gameData, triggeringPermanent, c.keyword())
                        : ctx.triggeringCard() != null && ctx.triggeringCard().hasKeyword(c.keyword());
            }
            case TriggeringPermanentPowerAtLeast c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                Integer power = triggeringPermanent != null
                        ? gameQueryService.getEffectivePower(gameData, triggeringPermanent)
                        : ctx.triggeringPermanentPowerAtTrigger();
                yield power != null && power >= c.threshold();
            }
            case TriggeringPermanentToughnessEqualsEventValue ignored -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield triggeringPermanent != null
                        && gameQueryService.getEffectiveToughness(gameData, triggeringPermanent)
                        == (eventValue != null ? eventValue : ctx.eventValue());
            }
            case TriggeringPermanentSharesCreatureTypeWithSource ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield source != null && triggeringPermanent != null
                        && gameQueryService.shareCreatureType(gameData, triggeringPermanent, source);
            }
            // "If it shares a mana value with one or more uncrossed digits": the triggering spell as it is on the stack
            // (X the number chosen for it, CR 202.3e; 0 cast face down), else the triggering card (the land played).
            case TriggeringCardManaValueIsUncrossedChosenDigit ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                Integer manaValue = ctx.triggeringSpell() != null
                        ? (ctx.triggeringSpell().isCastFaceDown() ? 0 : gameData.spellManaValueOf(ctx.triggeringSpell()))
                        : ctx.triggeringCard() != null ? gameData.manaValueOf(ctx.triggeringCard()) : null;
                yield source != null && manaValue != null
                        && sourceChoices(source, ctx).uncrossedDigitPosition(manaValue) >= 0;
            }
            case TriggeringCardMatches c -> ctx.triggeringCard() != null
                    && predicateEvaluationService.matchesCardPredicate(ctx.triggeringCard(), c.predicate(),
                    ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, ctx.controllerId(),
                    ctx.sourcePermanentId(), null, ctx.xValue(), ctx.sourcePermanent());
            case TriggeringPermanentHasSubtype c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield triggeringPermanent != null
                        ? gameQueryService.hasEffectiveSubtype(gameData, triggeringPermanent, c.subtype())
                        : ctx.triggeringCard() != null
                        && ctx.triggeringCard().getSubtypes().contains(c.subtype());
            }
            case SourceCounterCountParity c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                int counterCount = source == null
                        ? -1
                        : source.getCounters().values().stream().mapToInt(Integer::intValue).sum();
                yield source != null && c.parity().matches(counterCount);
            }
            case SourcePowerParity c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                int power = source == null ? 0
                        : GameQueryService.isStaticEvaluationActive()
                        ? gameQueryService.powerForStaticFilter(source)
                        : gameQueryService.getEffectivePower(gameData, source);
                yield source != null && c.parity().matches(power);
            }
            case SourceAddedManaThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && gameData.permanentsThatAddedManaWithAbilityThisTurn.contains(ctx.sourcePermanentId());
            case SourceExertedThisTurn ignored ->
                    ctx.sourcePermanentId() != null
                            && KeywordActionHistory.exerted(gameData.turnHistory(), ctx.sourcePermanentId());
            case SourceAttackedBattleThisTurn ignored ->
                    AttackHistory.attackedBattle(gameData.turnHistory(), ctx.sourcePermanentId());
            case SourceAttackingPlayer ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isAttacking() && source.getAttackTarget() != null
                        && gameData.playerIds.contains(source.getAttackTarget());
            }
            case DevouredCreature ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && !source.getDevouredCreatures().isEmpty();
            }
            case SourceUntapped ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && !source.isTapped();
            }
            case SourceStartedTurnUntapped ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isUntappedAtTurnStart();
            }
            case SourceBlockedOrWasBlockedByColorThisTurn c ->
                    BlockHistory.blockedOrWasBlockedBy(gameData.turnHistory(), ctx.sourcePermanentId(),
                            opponent -> opponent.colors().contains(c.color()));
            case SourceWasBlockedThisTurn ignored ->
                    BlockHistory.wasBlocked(gameData.turnHistory(), ctx.sourcePermanentId());
            case SourceAttackedThisCombat ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isAttackedThisCombat();
            }
            case SourceIsAttacking ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isAttacking();
            }
            case SourceIsBlocked ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isAttacking()
                        && (source.isBlockedWithoutBlockers() || countBlockersOfSource(gameData, ctx) > 0);
            }
            case SourceIsAttackingOrBlocking ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && (source.isAttacking() || source.isBlocking());
            }
            case SourceIsCreature ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && isCreatureForCondition(gameData, source);
            }
            case SourceIsEnchantment ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && gameQueryService.isEnchantment(gameData, source);
            }
            case SourceIsFaceDown ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isFaceDown();
            }
            case SourceIsOnBattlefield ignored -> ctx.sourcePermanentId() != null
                    && gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId()) != null;
            case SourceToughnessAtLeast c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null
                        && gameQueryService.findPermanentById(gameData, source.getId()) != null
                        && gameQueryService.getEffectiveToughness(gameData, source) >= c.threshold();
            }
            case SourcePowerAtLeast c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                int power = source == null ? 0
                        : gameQueryService.findPermanentById(gameData, source.getId()) == null
                                && source.getLastKnownPower() != null
                        ? source.getLastKnownPower()
                        : GameQueryService.isStaticEvaluationActive()
                        ? gameQueryService.powerForStaticFilter(source)
                        : gameQueryService.getEffectivePower(gameData, source);
                yield source != null && power >= c.threshold();
            }
            case SourceEntryCostPaid ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isEntryCostPaid();
            }
            case SourceIsTapped ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isTapped();
            }
            case SourceRemainsTapped c -> {
                Permanent source = ctx.sourcePermanentId() == null ? null
                        : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
                yield source != null && source.isTapped() && source.getUntapSequence() == c.untapSequence();
            }
            case SourceLibraryPlayPermissionUsedThisTurn ignored -> ctx.sourcePermanentId() != null
                    && gameData.oncePerTurnLibraryPlayPermissionsUsedThisTurn.contains(ctx.sourcePermanentId());
            case SourceIsAttached ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isAttached();
            }
            case SourceRoomDoorUnlocked c -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && source.isRoomDoorUnlocked(c.doorIndex());
            }
            case SourceIsToken ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null && gameQueryService.isToken(gameData, source);
            }
            case SacrificedCardMatches c -> sacrificedPermanentMatches(gameData, ctx, c);
            case TopCardOfLibraryColor c ->
                    isTopCardOfLibraryColor(gameData, ctx.controllerId(), c);
            case TopCardOfLibraryMatchesPredicate c ->
                    isTopCardOfLibraryMatchesPredicate(
                            gameData, ctx, firstConditionPlayer(gameData, ctx, c.libraryOwner()), c);
            case TopCardOfLibraryType c ->
                    isTopCardOfLibraryType(gameData, firstConditionPlayer(gameData, ctx, c.libraryOwner()), c);
            case BlockedByMinCreatures c ->
                    countBlockersOfSource(gameData, ctx) >= c.minBlockers();
            case BlockPairLesserPower c -> {
                Permanent attacker = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                Permanent blocker = ctx.targetId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.targetId());
                if (attacker == null || blocker == null) {
                    yield false;
                }
                int attackerPower = gameQueryService.getEffectivePower(gameData, attacker);
                int blockerPower = gameQueryService.getEffectivePower(gameData, blocker);
                yield c.lesser() == com.github.laxika.magicalvibes.model.effect.BlockParticipant.BLOCKER
                        ? blockerPower < attackerPower : attackerPower < blockerPower;
            }
            case SourceBlocksWithAtLeastAndOnlyMatchingBlockers c ->
                    sourceBlocksWithAtLeastAndOnlyMatchingBlockers(gameData, ctx, c);
            case ImprintedCardMatches c -> imprintedCardMatches(gameData, ctx, c);
            case ImprintedCardNameMatchesEnteringPermanent ignored ->
                    imprintedCardNameMatches(gameData, ctx);
            case OpponentControlsMoreCreatures c ->
                    anyOpponentControlsAtLeastNMoreCreatures(gameData, ctx, c.minimumCreatureDifference());
            case ControlsMoreCreaturesThanOpponent ignored ->
                    controlsMoreCreaturesThanOpponent(gameData, ctx);
            case APlayerControlsMoreCreaturesThanEachOtherPlayer c ->
                    c.creatureFilter() instanceof PermanentIsCreaturePredicate
                            ? aPlayerControlsMoreCreaturesThanEachOtherPlayer(gameData)
                            : aPlayerControlsMoreCreaturesThanEachOtherPlayer(gameData, c.creatureFilter(), ctx);
            case APlayerHasMoreCardsInHandThanEachOtherPlayer ignored ->
                    aPlayerHasMoreCardsInHandThanEachOtherPlayer(gameData);
            case APlayerHasMoreLifeThanEachOtherPlayer ignored ->
                    aPlayerHasMoreLifeThanEachOtherPlayer(gameData);
            case FirstUpkeepThisTurn ignored -> !gameData.currentUpkeepIsAdditional;
            case ActivePlayerIsMonarch ignored ->
                    gameData.activePlayerId != null && gameData.activePlayerId.equals(gameData.monarchPlayerId);
            case OpponentControlsMoreLands ignored ->
                    gameQueryService.anyOpponentControlsMoreLands(gameData, ctx.controllerId());
            case OpponentControlsNoPermanent c ->
                    opponentControlsNoMatchingPermanent(gameData, ctx, c.filter());
            case OpponentControlsPermanentCount c ->
                    opponentControlsAtLeastMatchingPermanents(gameData, ctx, c.minCount(), c.filter());
            case ChosenColorStrictlyMostCommonAmongOpponentNontokens ignored -> {
                Permanent source = sourcePermanent(gameData, ctx);
                yield source != null
                        && ChosenColorStrictlyMostCommonAmongOpponentNontokens.isStrictlyMostCommon(
                                gameData, source, ctx.controllerId(),
                                permanent -> GameQueryService.isStaticEvaluationActive()
                                        ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                                        : gameQueryService.getEffectiveColors(gameData, permanent));
            }
            case ColorMostCommonAmongAllPermanents c ->
                    isMostCommonPermanentColor(gameData, c.color());
            case CardsExiledThisTurn ignored ->
                    ZoneMoveHistory.anyArrival(gameData.turnHistory(), null, Zone.EXILE, move -> true);
            case AllNonartifactCreaturesShareColor ignored ->
                    allNonartifactCreaturesShareColor(gameData);
            case CardsLeftGraveyardThisTurn ignored ->
                    ctx.controllerId() != null
                            && ZoneMoveHistory.departures(gameData.turnHistory(), ctx.controllerId(), Zone.GRAVEYARD)
                            .findAny().isPresent();
            case CardsLeftGraveyardAtLeastThisTurn c ->
                    ctx.controllerId() != null
                            && ZoneMoveHistory.departures(gameData.turnHistory(), ctx.controllerId(), Zone.GRAVEYARD)
                            .count() >= c.minimum();
            case DescendedThisTurn ignored ->
                    ctx.controllerId() != null
                            && ZoneMoveHistory.anyArrival(gameData.turnHistory(), ctx.controllerId(), Zone.GRAVEYARD,
                            ZoneMoveHistory.CardMove::isPermanentCard);
            case WonClash ignored ->
                    ctx.controllerId() != null
                            && gameData.lastClashWonByController.getOrDefault(ctx.controllerId(), false);
        };
    }

    /**
     * Whether the event a collector found is the trigger event of an ability with {@code options}: its event condition
     * holds (CR 603.2). The intervening "if" is the stack door's to judge.
     */
    public boolean eventConditionMet(GameData gameData, TriggerOptions options, ConditionContext ctx) {
        return options.eventCondition() == null || isMet(gameData, options.eventCondition(), ctx);
    }

    /**
     * {@link #eventConditionMet(GameData, TriggerOptions, ConditionContext)} for {@code ability}, judged under the gain
     * it came through, so a gained ability reads only the choices made for it (CR 607.5a).
     */
    public boolean eventConditionMet(GameData gameData, TriggeredAbility ability, ConditionContext ctx) {
        return eventConditionMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()));
    }

    /**
     * Whether a triggered ability with {@code options} triggers as its trigger event occurs: its intervening "if" holds
     * (CR 603.4; it is checked again as the ability resolves) and its event condition holds (CR 603.2: an event that
     * doesn't meet it isn't the ability's trigger event).
     */
    public boolean triggerConditionsMet(GameData gameData, TriggerOptions options, ConditionContext ctx) {
        return triggerConditionsMet(gameData, options, ctx, null);
    }

    /** {@link #triggerConditionsMet(GameData, TriggerOptions, ConditionContext)} with the event's value. */
    public boolean triggerConditionsMet(GameData gameData, TriggerOptions options, ConditionContext ctx,
                                        int eventValue) {
        return triggerConditionsMet(gameData, options, ctx, Integer.valueOf(eventValue));
    }

    /**
     * {@link #triggerConditionsMet(GameData, TriggerOptions, ConditionContext)} for {@code ability}, judged under the
     * gain it came through, so a gained ability reads only the choices made for it (CR 607.5a).
     */
    public boolean triggerConditionsMet(GameData gameData, TriggeredAbility ability, ConditionContext ctx) {
        return triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()), null);
    }

    /** {@link #triggerConditionsMet(GameData, TriggeredAbility, ConditionContext)} with the event's value. */
    public boolean triggerConditionsMet(GameData gameData, TriggeredAbility ability, ConditionContext ctx,
                                        int eventValue) {
        return triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()),
                Integer.valueOf(eventValue));
    }

    /**
     * A {@link TriggerJudge} of the abilities a collector reads against {@code ctx}: whether each one's intervening "if"
     * and event condition hold ({@link #triggerConditionsMet(GameData, TriggeredAbility, ConditionContext)}), each
     * judged under the gain it came through.
     */
    public TriggerJudge judge(GameData gameData, ConditionContext ctx) {
        return ability -> triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()), null);
    }

    /** {@link #judge(GameData, ConditionContext)} with the event's value. */
    public TriggerJudge judge(GameData gameData, ConditionContext ctx, int eventValue) {
        return ability -> triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()),
                eventValue);
    }

    private boolean triggerConditionsMet(GameData gameData, TriggerOptions options, ConditionContext ctx,
                                         Integer eventValue) {
        return (options.interveningIf() == null || isMet(gameData, options.interveningIf(), ctx, eventValue))
                && (options.eventCondition() == null || isMet(gameData, options.eventCondition(), ctx, eventValue));
    }

    /**
     * True if any opponent controls at least {@code minimumDifference} more creatures than the
     * controller (Avatar of Might's cast-cost reduction).
     */
    private boolean anyOpponentControlsAtLeastNMoreCreatures(GameData gameData, ConditionContext ctx, int minimumDifference) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;
        int yourCreatures = countCreaturesControlled(gameData, controllerId);
        for (UUID candidateOpponentId : gameData.orderedPlayerIds) {
            if (candidateOpponentId.equals(controllerId)) continue;
            if (countCreaturesControlled(gameData, candidateOpponentId) >= yourCreatures + minimumDifference) {
                return true;
            }
        }
        return false;
    }

    /**
     * True if the controller has strictly more life than at least one opponent
     * (Feudkiller's Verdict).
     */
    private boolean controllerHasMoreLifeThanAnOpponent(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        int yourLife = gameData.getLife(controllerId);
        for (UUID candidateOpponentId : gameData.orderedPlayerIds) {
            if (candidateOpponentId.equals(controllerId)) continue;
            if (yourLife > gameData.getLife(candidateOpponentId)) {
                return true;
            }
        }
        return false;
    }

    private boolean anOpponentHasMoreLifeThanController(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        int yourLife = gameData.getLife(controllerId);
        for (UUID candidateOpponentId : gameData.orderedPlayerIds) {
            if (candidateOpponentId.equals(controllerId)) continue;
            if (gameData.getLife(candidateOpponentId) > yourLife) {
                return true;
            }
        }
        return false;
    }

    private boolean attackedOpponentHasMoreLifeThanAnotherOpponent(GameData gameData,
                                                                    ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackedOpponentId = ctx.targetId();
        if (controllerId == null
                || attackedOpponentId == null
                || !gameData.playerIds.contains(attackedOpponentId)
                || controllerId.equals(attackedOpponentId)) {
            return false;
        }

        int attackedOpponentLife = gameData.getLife(attackedOpponentId);
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(controllerId)
                        && !playerId.equals(attackedOpponentId))
                .anyMatch(playerId -> attackedOpponentLife > gameData.getLife(playerId));
    }

    private boolean anOpponentHasMoreCardsInHandThanController(GameData gameData, UUID controllerId,
                                                               int minimumDifference) {
        if (controllerId == null) return false;
        int yourHandSize = countCardsInHand(gameData, controllerId);
        for (UUID candidateOpponentId : gameData.orderedPlayerIds) {
            if (candidateOpponentId.equals(controllerId)) continue;
            if (countCardsInHand(gameData, candidateOpponentId) - yourHandSize >= minimumDifference) {
                return true;
            }
        }
        return false;
    }

    private boolean wayBehind(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        if (gameData.playersWhoWereWayBehindThisTurn.contains(controllerId)) return true;

        int yourLife = gameData.getLife(controllerId);
        int yourHandSize = countCardsInHand(gameData, controllerId);
        int yourCreatureCount = countCreaturesControlled(gameData, controllerId);
        for (UUID opponentId : gameData.orderedPlayerIds) {
            if (opponentId.equals(controllerId)) continue;
            if (gameData.getLife(opponentId) - yourLife >= 10
                    || countCardsInHand(gameData, opponentId) - yourHandSize >= 3
                    || countCreaturesControlled(gameData, opponentId) - yourCreatureCount >= 3) {
                return true;
            }
        }
        return false;
    }

    private boolean controllerHasMoreCardsInHandThanEachOpponent(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        int controllerHandSize = countCardsInHand(gameData, controllerId);
        for (UUID candidateOpponentId : gameData.orderedPlayerIds) {
            if (!candidateOpponentId.equals(controllerId)
                    && controllerHandSize <= countCardsInHand(gameData, candidateOpponentId)) {
                return false;
            }
        }
        return true;
    }

    /** Sum of the effective power of every creature the given player controls. */
    private int controlledCreaturesTotalPower(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        int totalPower = 0;
        for (Permanent permanent : battlefield) {
            if (isCreatureForCondition(gameData, permanent)) {
                totalPower += gameQueryService.getEffectivePower(gameData, permanent);
            }
        }
        return totalPower;
    }

    /** Sum of the effective toughness of every creature the given player controls. */
    private int controlledCreaturesTotalToughness(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        int totalToughness = 0;
        for (Permanent permanent : battlefield) {
            if (isCreatureForCondition(gameData, permanent)) {
                totalToughness += gameQueryService.getEffectiveToughness(gameData, permanent);
            }
        }
        return totalToughness;
    }

    /**
     * Whether the controller controls a creature tied for (or holding) the greatest effective power
     * among all creatures on the battlefield. False when they control no creature at all.
     */
    private boolean controlsCreatureWithGreatestPower(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;
        Integer bestControlled = null;
        Integer bestOverall = null;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!isCreatureForCondition(gameData, permanent)) continue;
                int power = gameQueryService.getEffectivePower(gameData, permanent);
                if (bestOverall == null || power > bestOverall) bestOverall = power;
                if (playerId.equals(controllerId) && (bestControlled == null || power > bestControlled)) {
                    bestControlled = power;
                }
            }
        }
        return bestControlled != null && bestControlled.equals(bestOverall);
    }

    private boolean controlsCreatureWithGreatestToughness(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;
        Integer bestControlled = null;
        Integer bestOverall = null;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!isCreatureForCondition(gameData, permanent)) continue;
                int toughness = gameQueryService.getEffectiveToughness(gameData, permanent);
                if (bestOverall == null || toughness > bestOverall) bestOverall = toughness;
                if (playerId.equals(controllerId) && (bestControlled == null || toughness > bestControlled)) {
                    bestControlled = toughness;
                }
            }
        }
        return bestControlled != null && bestControlled.equals(bestOverall);
    }

    /**
     * Whether every creature tied for the greatest effective power on the battlefield is controlled
     * by the condition's controller. Vacuously true with no creatures anywhere.
     */
    private boolean controlsEachCreatureWithGreatestPower(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;
        Integer bestOverall = null;
        boolean opponentHoldsBest = false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!isCreatureForCondition(gameData, permanent)) continue;
                int power = gameQueryService.getEffectivePower(gameData, permanent);
                if (bestOverall == null || power > bestOverall) {
                    bestOverall = power;
                    opponentHoldsBest = !playerId.equals(controllerId);
                } else if (power == bestOverall && !playerId.equals(controllerId)) {
                    opponentHoldsBest = true;
                }
            }
        }
        return !opponentHoldsBest;
    }

    private int countCreaturesControlled(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return 0;
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (isCreatureForCondition(gameData, permanent)) {
                count += CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService);
            }
        }
        return count;
    }

    private boolean allNonartifactCreaturesShareColor(GameData gameData) {
        Set<CardColor> sharedColors = EnumSet.allOf(CardColor.class);
        boolean foundCreature = false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!isCreatureForCondition(gameData, permanent)
                        || isArtifactForCondition(gameData, permanent)) {
                    continue;
                }
                foundCreature = true;
                Set<CardColor> colors = effectiveColorsForCondition(gameData, permanent);
                if (colors.isEmpty()) return false;
                sharedColors.retainAll(colors);
                if (sharedColors.isEmpty()) return false;
            }
        }
        return foundCreature && !sharedColors.isEmpty();
    }

    private boolean isArtifactForCondition(GameData gameData, Permanent permanent) {
        return GameQueryService.isStaticEvaluationActive()
                ? predicateEvaluationService.matchesStaticLeaf(permanent, ARTIFACT_FILTER)
                : gameQueryService.isArtifact(gameData, permanent);
    }

    private Set<CardColor> effectiveColorsForCondition(GameData gameData, Permanent permanent) {
        if (GameQueryService.isStaticEvaluationActive()) {
            CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
            if (state != null) return state.getColors();
        }
        return gameQueryService.getEffectiveColors(gameData, permanent);
    }

    private boolean controlsMoreCreaturesThanOpponent(GameData gameData, ConditionContext ctx) {
        UUID otherPlayerId = combatOpponent(gameData, ctx);
        return otherPlayerId != null
                && countCreaturesControlled(gameData, ctx.controllerId())
                > countCreaturesControlled(gameData, otherPlayerId);
    }

    /**
     * The player a "can't attack unless you control more … than defending player" / "can't block unless you control
     * more … than attacking player" restriction compares with: for an attack, the defending player of the attack it is
     * judged for (CR 508.5, 802.2a: each possible attack target in turn), and for a block the attacking player, the
     * active player (CR 506.2). {@code null} when neither is named (the controller's own turn and no attack target), so
     * the restriction is judged per attack target instead.
     */
    private UUID combatOpponent(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return null;
        UUID attacked = ctx.attackedTargetId();
        if (attacked == null && ctx.sourcePermanent() != null && ctx.sourcePermanent().isAttacking()) {
            attacked = ctx.sourcePermanent().getAttackTarget();
        }
        if (attacked != null) {
            return gameQueryService.defendingPlayerOfAttackTarget(gameData, attacked);
        }
        UUID activePlayerId = gameData.activePlayerId;
        return activePlayerId != null && !activePlayerId.equals(controllerId) ? activePlayerId : null;
    }

    private boolean controllerControlsFewerCreaturesThanEachOpponent(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        int controllerCreatureCount = countCreaturesControlled(gameData, controllerId);
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(controllerId)
                    && controllerCreatureCount >= countCreaturesControlled(gameData, playerId)) {
                return false;
            }
        }
        return true;
    }

    private boolean controllerControlsMoreCreaturesThanTargetSpellController(
            GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;
        return countCreaturesControlled(gameData, ctx.controllerId())
                > countCreaturesControlled(gameData, targetSpell.getControllerId());
    }

    private boolean targetSpellManaValueAtMostGreatestControlledPermanentManaValue(
            GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;
        targetSpell = CastingPermissionService.spellAsEffectsSeeIt(targetSpell);

        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        int greatestManaValue = battlefield.stream()
                .mapToInt(permanent -> gameQueryService.getPermanentManaValue(gameData, permanent))
                .max()
                .orElse(0);
        Card spellFace = targetSpell.isCastWithAdventure()
                && targetSpell.getPhysicalCard().getBackFaceCard() != null
                ? targetSpell.getPhysicalCard().getBackFaceCard() : targetSpell.getCard();
        com.github.laxika.magicalvibes.model.ManaCost spellCost = targetSpell.isCastFaceDown() ? null
                : gameData.manaCostOf(spellFace);
        int targetManaValue = spellCost == null
                ? (targetSpell.isCastFaceDown() ? 0 : gameData.manaValueOf(targetSpell.getCard()))
                : spellCost.getManaValue() + targetSpell.getXValue() * spellCost.getXSymbolCount();
        return targetManaValue <= greatestManaValue;
    }

    private boolean isMostCommonPermanentColor(GameData gameData, CardColor color) {
        Map<CardColor, Integer> counts = new java.util.EnumMap<>(CardColor.class);
        gameData.forEachPermanent((playerId, permanent) -> {
            Set<CardColor> permanentColors = GameQueryService.isStaticEvaluationActive()
                    ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                    : gameQueryService.getEffectiveColors(gameData, permanent);
            for (CardColor currentColor : permanentColors) {
                counts.merge(currentColor, 1, Integer::sum);
            }
        });
        int colorCount = counts.getOrDefault(color, 0);
        return counts.values().stream().allMatch(count -> colorCount >= count);
    }

    private boolean targetSpellSharesColorWithControlledCreature(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;

        Set<CardColor> spellColors = gameQueryService.getEffectiveCardColors(gameData,
                CastingPermissionService.spellAsEffectsSeeIt(targetSpell).getCard());
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (spellColors.isEmpty() || battlefield == null) return false;

        return battlefield.stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .map(permanent -> gameQueryService.getEffectiveColors(gameData, permanent))
                .anyMatch(creatureColors -> creatureColors.stream().anyMatch(spellColors::contains));
    }

    private boolean targetSpellWouldDestroyLandYouControl(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;

        return targetSpell.getEffectsToResolve().stream()
                .anyMatch(effect -> effectWouldDestroyLandYouControl(
                        gameData, targetSpell, effect, ctx.controllerId()));
    }

    private boolean effectWouldDestroyLandYouControl(GameData gameData, StackEntry targetSpell,
                                                     CardEffect effect, UUID controllerId) {
        ConditionContext targetSpellContext = ConditionContext.forStackEntry(targetSpell);
        if (effect instanceof ConditionalEffect conditional) {
            return isMet(gameData, conditional.condition(), targetSpellContext, targetSpell.getEventValue())
                    && effectWouldDestroyLandYouControl(gameData, targetSpell, conditional.wrapped(), controllerId);
        }
        if (effect instanceof SequenceEffect sequence) {
            return sequence.steps().stream()
                    .anyMatch(step -> effectWouldDestroyLandYouControl(gameData, targetSpell, step, controllerId));
        }
        if (effect instanceof RemovalEffect removal && removal.removalKind() == RemovalKind.DESTROY) {
            return targetSpell.targetsForEffect(effect).stream()
                    .map(targetId -> gameQueryService.findPermanentById(gameData, targetId))
                    .anyMatch(target -> target != null
                            && gameQueryService.isLand(gameData, target)
                            && !gameQueryService.hasKeyword(gameData, target, Keyword.INDESTRUCTIBLE)
                            && !gameData.hasFloatingEffectOnPermanent(target.getId(),
                            RemoveDamageFromTargetLandInsteadOfNextDestructionEffect.class)
                            && controllerId.equals(gameQueryService.findPermanentController(gameData, target.getId()))
                            && (effect.targetSpec().predicate() == null
                            || matchesPermanent(gameData, target, effect.targetSpec().predicate(), targetSpellContext)));
        }
        if (effect instanceof DestroyTargetPermanentEffect destroyAll && destroyAll.sweepsBoard()) {
            if (destroyAll.subject().declaresPlayerTarget()
                    && !controllerId.equals(targetSpell.getTargetId())) {
                return false;
            }
            return controlsMatchingLand(gameData, controllerId, destroyAll.setFilter(), targetSpellContext);
        }
        if (effect instanceof PlayerDestroysPermanentsEffect playerDestroys) {
            UUID affectedPlayerId = playerDestroys.player() instanceof PlayerSubject.You
                    ? targetSpell.getControllerId() : targetSpell.getTargetId();
            return controllerId.equals(affectedPlayerId)
                    && controlsMatchingLand(gameData, controllerId, playerDestroys.filter(), targetSpellContext);
        }
        return false;
    }

    private boolean controlsMatchingLand(GameData gameData, UUID controllerId,
                                         PermanentPredicate filter, ConditionContext ctx) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        return battlefield != null && battlefield.stream()
                .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                .filter(permanent -> !gameQueryService.hasKeyword(gameData, permanent, Keyword.INDESTRUCTIBLE))
                .filter(permanent -> !gameData.hasFloatingEffectOnPermanent(permanent.getId(),
                        RemoveDamageFromTargetLandInsteadOfNextDestructionEffect.class))
                .anyMatch(permanent -> matchesPermanent(gameData, permanent, filter, ctx));
    }

    private boolean aPlayerControlsMoreCreaturesThanEachOtherPlayer(GameData gameData) {
        int highestCreatureCount = -1;
        int playersWithMostCreatures = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            int creatureCount = countCreaturesControlled(gameData, playerId);
            if (creatureCount > highestCreatureCount) {
                highestCreatureCount = creatureCount;
                playersWithMostCreatures = 1;
            } else if (creatureCount == highestCreatureCount) {
                playersWithMostCreatures++;
            }
        }
        return playersWithMostCreatures == 1;
    }

    private boolean aPlayerControlsMoreCreaturesThanEachOtherPlayer(GameData gameData,
                                                                    PermanentPredicate creatureFilter,
                                                                    ConditionContext context) {
        int highestCreatureCount = -1;
        int playersWithMostCreatures = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            int creatureCount = countMatchingControlledPermanents(gameData, playerId, creatureFilter, context);
            if (creatureCount > highestCreatureCount) {
                highestCreatureCount = creatureCount;
                playersWithMostCreatures = 1;
            } else if (creatureCount == highestCreatureCount) {
                playersWithMostCreatures++;
            }
        }
        return playersWithMostCreatures == 1;
    }

    private int countMatchingControlledPermanents(GameData gameData, UUID playerId,
                                                   PermanentPredicate filter, ConditionContext context) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return 0;
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (matchesPermanent(gameData, permanent, filter, context)) {
                count += countContribution(gameData, permanent, filter);
            }
        }
        return count;
    }

    /** Whether one player has more life than each other player (Ghazbán Ogre's intervening "if"). */
    private static boolean aPlayerHasMoreLifeThanEachOtherPlayer(GameData gameData) {
        int highestLife = gameData.orderedPlayerIds.stream().mapToInt(gameData::getLife).max().orElse(0);
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> gameData.getLife(playerId) == highestLife)
                .limit(2)
                .count() == 1;
    }

    private boolean aPlayerHasMoreCardsInHandThanEachOtherPlayer(GameData gameData) {
        int highestHandSize = -1;
        int playersWithMostCards = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            int handSize = countCardsInHand(gameData, playerId);
            if (handSize > highestHandSize) {
                highestHandSize = handSize;
                playersWithMostCards = 1;
            } else if (handSize == highestHandSize) {
                playersWithMostCards++;
            }
        }
        return playersWithMostCards == 1;
    }

    /**
     * Creature check for condition evaluation. Inside static bonus computation
     * ({@link GameQueryService#isStaticEvaluationActive()}) the fully layered
     * {@link GameQueryService#isCreature} would recurse back into static assembly, so the
     * recursion-safe static filter matcher is used instead — the same contract
     * {@link #matchesPermanent} follows for permanent predicates.
     */
    private boolean isCreatureForCondition(GameData gameData, Permanent permanent) {
        return GameQueryService.isStaticEvaluationActive()
                ? predicateEvaluationService.matchesStaticLeaf(permanent, CREATURE_FILTER)
                : gameQueryService.isCreature(gameData, permanent);
    }

    /** True if any opponent controls strictly more lands than the controller (Gift of Estates). */
    private boolean controlsVillainWithGreaterManaValueThanTarget(GameData gameData,
                                                                    ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) {
            return false;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (target == null || battlefield == null) {
            return false;
        }
        PermanentPredicate villain = new PermanentHasSubtypePredicate(CardSubtype.VILLAIN);
        return battlefield.stream()
                .filter(permanent -> matchesPermanent(gameData, permanent, villain, ctx))
                .anyMatch(permanent -> gameQueryService.getPermanentManaValue(gameData, permanent)
                        > gameQueryService.getPermanentManaValue(gameData, target));
    }

    /**
     * Resolves the source permanent from the context, preferring the permanent handed in by
     * the call site and falling back to a battlefield lookup by id.
     */
    private boolean isCastFromControllersZone(GameData gameData, ConditionContext ctx) {
        Permanent source = sourcePermanent(gameData, ctx);
        return source != null && ctx.controllerId() != null
                && ctx.controllerId().equals(source.getCastFromGraveyardOwnerId());
    }

    /**
     * What mana was spent to cast {@code ctx}'s source: what the permanent the spell became recorded as it resolved
     * (CR 400.7d); for a source that isn't a permanent, the payment of the spell that is cast or on the stack, none for
     * a copy of a spell (CR 707.10).
     */
    private static ManaSpentOnCast manaSpentOnCast(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanent() != null) {
            return ctx.sourcePermanent().getManaSpentOnCast();
        }
        return ctx.sourceCard() == null || ctx.copiedSpell() ? ManaSpentOnCast.NONE
                : gameData.manaSpentOnCast(ctx.sourceCard().getId());
    }

    /**
     * Whether the spell or permanent {@code ctx} reads, cast from a hand, was cast from another player's hand (Sen
     * Triplets) rather than its caster's: the spell being resolved, or else the source permanent its spell made.
     */
    private boolean isCastFromAnotherPlayersHand(GameData gameData, ConditionContext ctx) {
        StackEntry entry = ctx.resolvingEntry();
        if (entry != null && entry.getSourceZone() == Zone.HAND) {
            return !entry.wasCastFrom(Zone.HAND);
        }
        Permanent source = sourcePermanent(gameData, ctx);
        return source != null && source.isCastFromAnotherPlayersHand();
    }

    /**
     * "You cast it from your hand": the spell or permanent {@code ctx} reads was cast from its caster's own hand, and
     * that caster is its controller, not a player it was taken from (CR 109.5).
     */
    private boolean isCastFromControllersHand(GameData gameData, ConditionContext ctx) {
        if (isCastFromAnotherPlayersHand(gameData, ctx)) {
            return false;
        }
        Permanent source = sourcePermanent(gameData, ctx);
        return source != null
                ? java.util.Objects.equals(source.getCastControllerId(), ctx.controllerId())
                : isResolvingSpellsCasterItsController(ctx);
    }

    /**
     * Whether the player controlling the resolving spell is the one who cast it: a player who gained control of the
     * spell didn't cast it (CR 109.5). True for a context with no stack entry, which has no other player to name.
     */
    private static boolean isResolvingSpellsCasterItsController(ConditionContext ctx) {
        return ctx.resolvingEntry() == null
                || java.util.Objects.equals(ctx.resolvingEntry().getCasterId(), ctx.controllerId());
    }

    private boolean isOwnedBy(GameData gameData, Card card, UUID playerId) {
        if (playerId == null) return false;
        if (card.getOwnerId() != null) return playerId.equals(card.getOwnerId());
        return gameData.startingDeckCardIds.getOrDefault(playerId, java.util.Set.of()).contains(card.getId());
    }

    /**
     * Evolve's comparison (CR 702.100a): the triggering permanent and the source, each as it is on the battlefield or
     * as it last existed there (CR 608.2h); a permanent on the battlefield that isn't a creature never compares
     * (CR 702.100c).
     */
    private boolean triggeringPermanentHasGreaterPowerOrToughnessThanSource(GameData gameData, ConditionContext ctx) {
        int[] triggering = creatureStats(gameData, ctx.triggeringPermanentId(), null);
        int[] source = creatureStats(gameData, ctx.sourcePermanentId(), ctx.sourcePermanent());
        return triggering != null && source != null
                && (triggering[0] > source[0] || triggering[1] > source[1]);
    }

    /**
     * The power and toughness of the permanent {@code permanentId}: its current ones while it is on the battlefield
     * ({@code null} if it isn't a creature), else its last-known ones, from its departure snapshot or else
     * {@code fallback}; {@code null} when nothing is known.
     */
    private int[] creatureStats(GameData gameData, UUID permanentId, Permanent fallback) {
        Permanent live = permanentId == null ? null : gameQueryService.findPermanentById(gameData, permanentId);
        if (live != null) {
            return gameQueryService.isCreature(gameData, live)
                    ? new int[]{gameQueryService.getEffectivePower(gameData, live),
                    gameQueryService.getEffectiveToughness(gameData, live)}
                    : null;
        }
        Permanent lastKnown = permanentId == null ? null : gameData.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> snapshot.getId().equals(permanentId))
                .findFirst().orElse(fallback);
        if (lastKnown == null) {
            return null;
        }
        return new int[]{
                lastKnown.getLastKnownPower() != null ? lastKnown.getLastKnownPower()
                        : gameQueryService.getEffectivePower(gameData, lastKnown),
                lastKnown.getLastKnownToughness() != null ? lastKnown.getLastKnownToughness()
                        : gameQueryService.getEffectiveToughness(gameData, lastKnown)};
    }

    /**
     * {@link AnotherCreatureOnBattlefield}: how many creatures other than the triggering permanent are on the
     * battlefield, with, while the creatures of one death event are being looked back at (CR 603.10a), the others that
     * died with it (the source excepted).
     */
    private long otherCreatureCount(GameData gameData, ConditionContext ctx) {
        UUID triggeringPermanentId = ctx.triggeringPermanentId();
        Set<UUID> others = new HashSet<>();
        gameData.forEachPermanent((playerId, permanent) -> {
            if (!permanent.getId().equals(triggeringPermanentId) && gameQueryService.isCreature(gameData, permanent)) {
                others.add(permanent.getId());
            }
        });
        gameData.simultaneousDyingCreatures.forEach((id, creature) -> {
            if (!id.equals(triggeringPermanentId) && !id.equals(ctx.sourcePermanentId())
                    && gameQueryService.isCreature(gameData, creature)) {
                others.add(id);
            }
        });
        return others.size();
    }

    /**
     * What {@code source} chose for the abilities the condition is judged for: those gained with the judged ability
     * ({@link ConditionContext#gainLink()}), or its own (CR 607.5a).
     */
    private static ScopedChoices sourceChoices(Permanent source, ConditionContext ctx) {
        return source.choicesFor(ctx.gainLink());
    }

    private Permanent sourcePermanent(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() != null) {
            Permanent live = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (live != null) return live;
        }
        if (ctx.sourcePermanent() == null && ctx.sourcePermanentId() != null) {
            // The source left the battlefield: use its last known information (CR 608.2h).
            return gameData.departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> snapshot.getId().equals(ctx.sourcePermanentId()))
                    .findFirst().orElse(null);
        }
        return ctx.sourcePermanent();
    }

    /** "If it's a land card": one of the cards the reveal step showed matches, judged as it is now where it is. */
    /**
     * {@link VoteResult}: the option's votes in the entry's most recent vote against each other option's. The vote is
     * tied when more than one option got the most votes (Plea for Power's ruling); no vote cast at all fails.
     */
    private static boolean voteResult(StepOutcome vote, VoteResult condition) {
        if (vote.votes().isEmpty()) {
            return false;
        }
        Map<String, Integer> tally = new HashMap<>();
        vote.votes().forEach(cast -> tally.merge(cast.choice(), 1, Integer::sum));
        int mine = tally.getOrDefault(condition.option(), 0);
        int most = Collections.max(tally.values());
        long withMost = tally.values().stream().filter(count -> count == most).count();
        boolean moreVotes = mine == most && withMost == 1;
        return switch (condition.reading()) {
            case MORE_VOTES -> moreVotes;
            case MORE_VOTES_OR_TIED -> moreVotes || withMost > 1;
            case ANY_VOTES -> mine > 0;
        };
    }

    /**
     * A card the most recent library search found matches the condition's card filter, judged as it is now wherever the
     * search put it (on the battlefield as its card), with the resolving entry's X ("less than the sacrificed
     * permanent's mana value").
     */
    private boolean searchedCardMatches(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        CardPredicate filter = boundCardFilter(gameData, ctx, condition.cardFilter());
        return ctx.resolutionResults().outcome(StepKind.SEARCH).objectIds().stream().anyMatch(id -> {
            Card card = gameQueryService.findCardById(gameData, id);
            return card != null && predicateEvaluationService.matchesCardPredicate(card, filter,
                    ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, gameData.ownerOf(card),
                    ctx.sourcePermanentId(), null, ctx.xValue(), ctx.sourcePermanent());
        });
    }

    /**
     * A player the most recent step of the condition's kind recorded has the condition's relation to the controller
     * ("if a player is dealt damage this way", "if you win the bidding").
     */
    /**
     * "If that creature dies this way": a permanent the condition's destroy or sacrifice step removed was put into a
     * graveyard from the battlefield (CR 700.4), a token included, matching the filter as it last existed (CR 608.2h).
     */
    private boolean diedThisWay(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        boolean sacrifice = condition.kind() == StepKind.SACRIFICE;
        Set<UUID> recorded = new HashSet<>(ctx.resolutionResults().outcome(condition.kind()).objectIds());
        for (DepartureResult result : ctx.resolutionResults().departures(condition.kind())) {
            if (!(sacrifice ? result.sacrificed() : result.destroyed()) || !recorded.contains(result.permanentId())) {
                continue;
            }
            Permanent lastKnown = permanentOrLastKnown(gameData, result.permanentId());
            if (!result.died(lastKnown != null && lastKnown.getCard().isToken())) {
                continue;
            }
            if (condition.filter() == null
                    || lastKnown != null && matchesPermanent(gameData, lastKnown, condition.filter(), ctx)) {
                return true;
            }
        }
        return false;
    }

    /**
     * "If two cards that share a card type are discarded this way", "if two cards that share all their card types were
     * milled this way": two of the cards the step recorded, as each is now wherever it went, share a card type or have
     * exactly the same card types; supertypes and subtypes don't count.
     */
    private boolean twoCardsShareTypes(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        StepOutcome outcome = ctx.resolutionResults().outcome(condition.kind());
        List<Set<CardType>> typeSets = Stream.concat(outcome.objectIds().stream(),
                        outcome.movedCards().stream().map(MovedCard::cardId))
                .distinct()
                .map(id -> gameQueryService.findCardById(gameData, id))
                .filter(Objects::nonNull)
                .map(card -> {
                    Set<CardType> types = EnumSet.noneOf(CardType.class);
                    for (CardType type : CardType.values()) {
                        if (card.hasType(type)) {
                            types.add(type);
                        }
                    }
                    return types;
                })
                .toList();
        for (int i = 0; i < typeSets.size(); i++) {
            for (int j = i + 1; j < typeSets.size(); j++) {
                Set<CardType> first = typeSets.get(i);
                Set<CardType> second = typeSets.get(j);
                boolean shares = condition.shared() == HappenedThisWay.SharedTypes.ALL_CARD_TYPES
                        ? first.equals(second)
                        : first.stream().anyMatch(second::contains);
                if (shares) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean recordedPlayerMatches(ConditionContext ctx, HappenedThisWay condition) {
        return ctx.resolutionResults().outcome(condition.kind()).playerIds().stream().anyMatch(playerId ->
                switch (condition.player()) {
                    case ANY -> true;
                    case SELF -> playerId.equals(ctx.controllerId());
                    case OPPONENT -> ctx.controllerId() != null && !playerId.equals(ctx.controllerId());
                });
    }

    private boolean revealedCardMatches(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        return ctx.resolutionResults().outcome(StepKind.REVEAL).movedCards().stream().anyMatch(shown -> {
            Card card = gameQueryService.findCardById(gameData, shown.cardId());
            return card != null && predicateEvaluationService.matchesCardPredicate(card, condition.cardFilter(),
                    ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, shown.ownerId(),
                    ctx.sourcePermanentId(), null, ctx.xValue(), ctx.sourcePermanent());
        });
    }

    /**
     * "If the sacrificed permanent was …": the permanent as it last existed on the battlefield for a permanent filter
     * (CR 608.2h); for a card filter its card, the snapshot of the permanent's card when the entry recorded no card (a
     * copy refers to the original's sacrificed permanent, CR 707.10).
     */
    private boolean sacrificedPermanentMatches(GameData gameData, ConditionContext ctx, SacrificedCardMatches c) {
        if (c.permanentFilter() != null) {
            return ctx.sacrificedPermanent() != null
                    && matchesPermanent(gameData, ctx.sacrificedPermanent(), c.permanentFilter(), ctx);
        }
        Card sacrificed = ctx.sacrificedCard() != null ? ctx.sacrificedCard()
                : ctx.sacrificedPermanent() != null ? ctx.sacrificedPermanent().getCard() : null;
        return sacrificed != null && predicateEvaluationService.matchesCardPredicate(
                sacrificed, c.filter(), null, gameData, sacrificed.getOwnerId());
    }

    /**
     * Matches a permanent against a predicate. Static bonus computation must use the
     * recursion-safe static filter matcher (the general matcher can re-enter static bonus
     * computation via e.g. creature checks); every other context uses the general matcher.
     */
    private boolean matchesPermanent(GameData gameData, Permanent permanent, PermanentPredicate filter,
                                     ConditionContext ctx) {
        // Pass source card/controller so ownership and "is source" predicates work in conditions
        // (e.g. Gisela's "own and control Gisela and Bruna" intervening-if).
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(ctx.controllerId())
                .withSourcePermanentSnapshot(ctx.sourcePermanent())
                // The object, not only its card: a source that left and came back is another permanent (CR 400.7).
                .withSourcePermanentId(ctx.sourcePermanentId())
                .withXValue(ctx.xValue())
                .withMadness(ctx.madness())
                .withGainLink(ctx.gainLink());
        if (ctx.sourceCard() != null) {
            filterContext = filterContext.withSourceCardId(ctx.sourceCard().getId());
        } else if (ctx.sourcePermanent() != null) {
            filterContext = filterContext.withSourceCardId(ctx.sourcePermanent().getOriginalCard().getId());
        }
        if (GameQueryService.isStaticEvaluationActive()) {
            return predicateEvaluationService.matchesStaticFilter(permanent, filter, filterContext);
        }
        return predicateEvaluationService.matchesPermanentPredicate(permanent, filter, filterContext);
    }

    /** Returns {@code true} if the given permanent is the condition's own source. */
    private boolean isSource(Permanent permanent, ConditionContext ctx) {
        if (ctx.sourcePermanentId() != null) {
            return permanent.getId().equals(ctx.sourcePermanentId());
        }
        return ctx.sourceCard() != null && permanent.getCard() == ctx.sourceCard();
    }

    /** True when the stack entry's source card object is still in its controller's command zone. */
    private boolean isSourceCardInCommandZone(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() != null) return false;
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        List<Card> commandZone = gameData.playerCommandZones.get(ctx.controllerId());
        return commandZone != null && commandZone.contains(ctx.sourceCard());
    }

    /** True when the source card is represented by a permanent on a battlefield. */
    private boolean isSourceCardOnBattlefield(GameData gameData, ConditionContext ctx) {
        return ctx.sourcePermanentId() != null
                && gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId()) != null;
    }

    /**
     * "This card" outside the battlefield: the physical card of the source permanent, which is not the card a copy or a
     * back face shows ({@link StackEntry#getSourceObjectCard()}), else the source card.
     */
    private static Card sourceObjectCard(ConditionContext ctx) {
        if (ctx.resolvingEntry() != null && ctx.resolvingEntry().getCard() == ctx.sourceCard()) {
            return ctx.resolvingEntry().getSourceObjectCard();
        }
        return ctx.sourcePermanent() != null && ctx.sourcePermanent().getOriginalCard() != null
                ? ctx.sourcePermanent().getOriginalCard() : ctx.sourceCard();
    }

    /** True when the source card object is in a graveyard, with {@code controllersOnly} the source's controller's. */
    private boolean isSourceCardInGraveyard(GameData gameData, ConditionContext ctx, boolean controllersOnly) {
        Card source = sourceObjectCard(ctx);
        return source != null && gameData.playerGraveyards.entrySet().stream()
                .filter(graveyard -> !controllersOnly || graveyard.getKey().equals(ctx.controllerId()))
                .map(Map.Entry::getValue)
                .flatMap(List::stream)
                .anyMatch(card -> card.getId().equals(source.getId()));
    }

    /** True when the source card is currently in exile. */
    private boolean isSourceCardInExile(GameData gameData, ConditionContext ctx) {
        Card source = sourceObjectCard(ctx);
        return source != null && gameData.findExiledCard(source.getId()) != null;
    }

    /** True when the source card's printed toughness plus its perpetual modifiers meets the threshold. */
    private boolean sourceCardToughnessAtLeast(GameData gameData, ConditionContext ctx, int threshold) {
        if (ctx.sourceCard() == null || ctx.sourceCard().getToughness() == null) return false;
        CardPowerToughnessModifier modifier = gameData.perpetualCardPowerToughnessModifiers
                .get(ctx.sourceCard().getId());
        int toughness = ctx.sourceCard().getToughness() + (modifier == null ? 0 : modifier.toughness());
        return toughness >= threshold;
    }

    /** True when the source card is suspended (CR 702.62b). */
    private boolean isSourceCardSuspended(GameData gameData, ConditionContext ctx) {
        return ctx.sourceCard() != null && gameData.isSuspended(ctx.sourceCard().getId());
    }

    /**
     * Metalcraft: three or more controlled artifacts. Static bonus computation cannot call the
     * general artifact check — it re-enters static bonus computation — so it counts through
     * {@link PredicateEvaluationService#matchesStaticLeaf}, which reads the layer-4 state
     * already computed for the in-flight pass (CR 613.1d). Counting printed types only made an
     * Equipment's "equipped creature is an artifact" invisible here while the layered
     * {@code isCreature} path saw it, animating a Rusted Relic as a 0/0 that then died to
     * CR 704.5f.
     */
    private boolean isMetalcraftMet(GameData gameData, ConditionContext ctx) {
        // No controller (e.g. static self bonus computed while the permanent is being removed):
        // controller-dependent conditions are simply not met
        if (ctx.controllerId() == null) return false;
        if (!GameQueryService.isStaticEvaluationActive()) {
            return gameQueryService.isMetalcraftMet(gameData, ctx.controllerId());
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream()
                .filter(permanent -> predicateEvaluationService.matchesStaticLeaf(permanent, ARTIFACT_FILTER))
                .count() >= 3;
    }

    private boolean basicLandTypesAmongControlledLandsAtLeast(GameData gameData,
                                                               ConditionContext ctx,
                                                               int threshold) {
        if (ctx.controllerId() == null) return false;
        Set<CardSubtype> basicLandTypes = EnumSet.noneOf(CardSubtype.class);
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        for (Permanent permanent : battlefield) {
            if (GameQueryService.isStaticEvaluationActive()) {
                basicLandTypes.addAll(gameQueryService.basicLandTypesForStaticEvaluation(gameData, permanent));
            } else if (gameQueryService.isLand(gameData, permanent)) {
                basicLandTypes.addAll(gameQueryService.effectiveBasicLandTypes(gameData, permanent));
            }
        }
        return basicLandTypes.size() >= threshold;
    }

    /** Coven: three or more controlled creatures with different effective powers. */
    /**
     * Whether the controller has a maximum hand size other than seven. Computing the maximum hand size
     * reads the active static abilities of the controller's permanents, which can evaluate this same
     * condition again (Learned Learner); the nested evaluation is treated as unmet so it cannot recurse.
     */
    private boolean isMaximumHandSizeOtherThanSeven(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || turnCleanupService == null) return false;
        Set<UUID> evaluating = HAND_SIZE_EVALUATION.get();
        if (!evaluating.add(ctx.controllerId())) return false;
        try {
            return !turnCleanupService.hasNoMaximumHandSize(gameData, ctx.controllerId())
                    && turnCleanupService.getMaxHandSize(gameData, ctx.controllerId()) != 7;
        } finally {
            evaluating.remove(ctx.controllerId());
            if (evaluating.isEmpty()) {
                HAND_SIZE_EVALUATION.remove();
            }
        }
    }

    private boolean isCovenMet(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        if (!GameQueryService.isStaticEvaluationActive()) {
            return gameQueryService.isCovenMet(gameData, ctx.controllerId());
        }
        Set<UUID> evaluatingControllers = COVEN_EVALUATION.get();
        if (!evaluatingControllers.add(ctx.controllerId())) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
            if (battlefield == null) return false;
            return battlefield.stream()
                    .filter(permanent -> predicateEvaluationService.matchesStaticLeaf(permanent, CREATURE_FILTER))
                    .map(gameQueryService::powerFromStaticBoard)
                    .distinct()
                    .limit(3)
                    .count() >= 3;
        }
        try {
            return gameQueryService.isCovenMet(gameData, ctx.controllerId());
        } finally {
            evaluatingControllers.remove(ctx.controllerId());
            if (evaluatingControllers.isEmpty()) {
                COVEN_EVALUATION.remove();
            }
        }
    }

    /**
     * Whether the source currently has the keyword after the layered ability pass (so a later grant of the
     * keyword restores it after an earlier removal). A conditional static ability that depends on its own
     * source's keywords re-enters the layered pass; the nested evaluation falls back to the permanent's own
     * keyword state instead of recursing.
     */
    private boolean selfHasKeyword(GameData gameData, Permanent source, Keyword keyword) {
        Set<UUID> evaluating = SELF_KEYWORD_EVALUATION.get();
        if (!evaluating.add(source.getId())) {
            return source.hasKeyword(keyword);
        }
        try {
            return gameQueryService.hasKeyword(gameData, source, keyword);
        } finally {
            evaluating.remove(source.getId());
            if (evaluating.isEmpty()) {
                SELF_KEYWORD_EVALUATION.remove();
            }
        }
    }

    /**
     * Delirium: four or more distinct card types among non-token cards in the controller's
     * graveyard (mirrors {@code CardTypesAmongCardsInGraveyard} with CONTROLLER scope).
     */
    private boolean isDeliriumMet(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null || graveyard.isEmpty()) return false;
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        for (Card card : graveyard) {
            if (card.isToken()) continue;
            if (card.getType() != null) {
                found.add(card.getType());
            }
            found.addAll(card.getAdditionalTypes());
        }
        return found.size() >= 4;
    }

    private boolean cardTypesAmongCardsInGraveyardAtLeast(
            GameData gameData, ConditionContext ctx, int threshold) {
        if (ctx.controllerId() == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null || graveyard.isEmpty()) return false;
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        for (Card card : graveyard) {
            if (card.isToken()) continue;
            if (card.getType() != null) {
                found.add(card.getType());
            }
            found.addAll(card.getAdditionalTypes());
        }
        return found.size() >= threshold;
    }

    private boolean permanentTypesInGraveyardAtLeast(GameData gameData, ConditionContext ctx, int threshold) {
        if (ctx.controllerId() == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null || graveyard.isEmpty()) return false;
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        for (Card card : graveyard) {
            if (card.isToken()) continue;
            if (card.getType() != null && PERMANENT_CARD_TYPES.contains(card.getType())) {
                found.add(card.getType());
            }
            card.getAdditionalTypes().stream()
                    .filter(PERMANENT_CARD_TYPES::contains)
                    .forEach(found::add);
        }
        return found.size() >= threshold;
    }

    private boolean distinctManaValuesAmongCardsInGraveyardAtLeast(
            GameData gameData, ConditionContext ctx, int threshold) {
        if (ctx.controllerId() == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null || graveyard.isEmpty()) return false;
        Set<Integer> found = new HashSet<>();
        for (Card card : graveyard) {
            if (!card.isToken()) {
                found.add(gameData.manaValueOf(card));
            }
        }
        return found.size() >= threshold;
    }

    private boolean devotionToColorAtLeast(GameData gameData, ConditionContext ctx,
                                           DevotionToColorAtLeast condition) {
        return gameQueryService.getDevotionToColor(gameData, ctx.controllerId(), condition.color())
                >= condition.threshold();
    }

    private boolean devotionToColorsAtLeast(GameData gameData, ConditionContext ctx,
                                            DevotionToColorsAtLeast condition) {
        return gameQueryService.getDevotionToColors(gameData, ctx.controllerId(), condition.colors())
                >= condition.threshold();
    }

    private boolean isSourceEquipped(GameData gameData, ConditionContext ctx) {
        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) return false;
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            // CR 608.2h: a source that has left the battlefield is judged by its last-known information.
            Permanent snapshot = ctx.sourcePermanent();
            Integer lastKnownEquipment = snapshot == null ? null : snapshot.getLastKnownEquipmentCount();
            return lastKnownEquipment != null && lastKnownEquipment > 0;
        }
        return gameQueryService.isEquipped(gameData, source);
    }

    private boolean equippedCreatureDidntDealCombatDamageToCreatureThisTurn(GameData gameData,
                                                                             ConditionContext ctx) {
        Permanent equipment = ctx.sourcePermanent();
        if (equipment == null && ctx.sourcePermanentId() != null) {
            equipment = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        }
        if (equipment == null || !equipment.isAttached()) return false;
        UUID equippedCreatureId = equipment.getAttachedTo();
        return equippedCreatureId != null
                && gameQueryService.findPermanentById(gameData, equippedCreatureId) != null
                && !DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(equippedCreatureId)).and(DamageHistory.toCreature()));
    }

    private boolean equippedCreatureHasAtLeastEquipment(GameData gameData, ConditionContext ctx, int minimum) {
        Permanent equipment = ctx.sourcePermanent();
        if (equipment == null && ctx.sourcePermanentId() != null) {
            equipment = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        }
        if (equipment == null || !equipment.isAttached()) return false;

        UUID equippedCreatureId = equipment.getAttachedTo();
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.isAttached()
                        && equippedCreatureId.equals(permanent.getAttachedTo())
                        && gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.EQUIPMENT)) {
                    count++;
                    if (count >= minimum) return true;
                }
            }
        }
        return false;
    }

    private boolean isSourceEnchanted(GameData gameData, ConditionContext ctx) {
        return countAurasAttachedToSource(gameData, ctx) > 0;
    }

    private int countAurasAttachedToSource(GameData gameData, ConditionContext ctx) {
        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) return 0;
        if (gameQueryService.findPermanentById(gameData, sourcePermanentId) == null
                && ctx.sourcePermanent() != null && ctx.sourcePermanent().getLastKnownAuraCount() != null) {
            return ctx.sourcePermanent().getLastKnownAuraCount();
        }
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(playerId);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (sourcePermanentId.equals(perm.getAttachedTo())
                        && gameQueryService.hasEffectiveSubtype(gameData, perm, CardSubtype.AURA)) {
                    count++;
                }
            }
        }
        return count;
    }

    private int countEquipmentAttachedToSource(GameData gameData, ConditionContext ctx) {
        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) return 0;
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(playerId);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isAttached()
                        && gameQueryService.hasEffectiveSubtype(gameData, perm, CardSubtype.EQUIPMENT)
                        && sourcePermanentId.equals(perm.getAttachedTo())) {
                    count++;
                }
            }
        }
        return count;
    }

    private boolean controlsMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx));
    }

    /**
     * Matches controlled permanents against every player's designated commander identities.
     */
    private boolean controlsCommander(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;

        return battlefield.stream().anyMatch(permanent -> !gameData.commanderCardsOf(permanent).isEmpty());
    }

    private boolean controllerControlsOwnCommander(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;

        return battlefield.stream().anyMatch(permanent -> gameData.isCommanderOf(controllerId, permanent));
    }

    private boolean controllerControlsCommander(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;

        // A commander counts whoever owns it: "if you control a commander" only looks at control
        return battlefield.stream().anyMatch(permanent -> !gameData.commanderCardsOf(permanent).isEmpty());
    }

    private boolean targetPlayerControlsMatchingPermanent(GameData gameData, ConditionContext ctx,
                                                           PermanentPredicate filter) {
        UUID targetPlayerId = ctx.targetId();
        if (targetPlayerId == null) return false;

        if (!gameData.playerIds.contains(targetPlayerId)) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetPlayerId);
            if (target == null) return false;
            targetPlayerId = gameQueryService.findPermanentController(gameData, target.getId());
        }

        if (targetPlayerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(targetPlayerId);
        if (battlefield == null) return false;
        return battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx));
    }

    private boolean targetPlayerIsAfraidOfController(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID targetPlayerId = ctx.targetId();
        if (controllerId == null || targetPlayerId == null || controllerId.equals(targetPlayerId)) {
            return false;
        }

        boolean afraidOfEntry = EntryHistory.entriesUnder(gameData.turnHistory(), controllerId)
                .anyMatch(entry -> EntryHistory.enteredAsFaceDownCreature(entry)
                        || isAfraidOfCard(EntryHistory.enteredAs(entry)));
        if (afraidOfEntry) {
            return true;
        }
        // A Horror, Nightmare, enchantment or face-down creature the controller controlled attacked them, as it was
        // declared, whatever happened to it since (an attack on a planeswalker or battle scares no one).
        return AttackHistory.playerAttackedWith(gameData.turnHistory(), targetPlayerId, controllerId,
                this::isAfraidOfAttacker);
    }

    private boolean isAfraidOfCard(Card card) {
        return card.hasType(CardType.CREATURE) && (card.hasType(CardType.ENCHANTMENT)
                || card.getSubtypes().contains(CardSubtype.HORROR)
                || card.getSubtypes().contains(CardSubtype.NIGHTMARE));
    }

    /** Whether an attacker, as it was declared, makes the player it attacked afraid of its controller. */
    private boolean isAfraidOfAttacker(Permanent declared) {
        Card card = declared.getCard();
        return declared.isFaceDown() || card.hasType(CardType.ENCHANTMENT)
                || card.getSubtypes().contains(CardSubtype.HORROR)
                || card.getSubtypes().contains(CardSubtype.NIGHTMARE);
    }

    private boolean activePlayerControlsMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (gameData.activePlayerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
        if (battlefield == null) return false;
        return battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx));
    }

    private boolean activePlayerControlsMoreLandsThanEachOtherPlayer(GameData gameData) {
        UUID activePlayerId = gameData.activePlayerId;
        if (activePlayerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(activePlayerId)
                    && !gameQueryService.controlsMoreLandsThan(gameData, activePlayerId, playerId)) {
                return false;
            }
        }
        return true;
    }

    private boolean controllerControlsMorePermanentsThanEachOtherPlayer(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        int controllerCount = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).size();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(controllerId)
                    && controllerCount <= gameData.playerBattlefields.getOrDefault(playerId, List.of()).size()) {
                return false;
            }
        }
        return true;
    }

    private boolean controlsAnotherMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream()
                .anyMatch(p -> !isSource(p, ctx) && matchesPermanent(gameData, p, filter, ctx));
    }

    /**
     * The source's chosen player controls a matching permanent; never when no player was chosen for the source's
     * abilities (CR 607.5a).
     */
    private boolean chosenPlayerControlsMatchingPermanent(GameData gameData, ConditionContext ctx,
                                                          PermanentPredicate filter) {
        Permanent source = sourcePermanent(gameData, ctx);
        UUID chosenPlayerId = source == null ? null : sourceChoices(source, ctx).player();
        if (chosenPlayerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(chosenPlayerId);
        return battlefield != null && battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx));
    }

    private boolean opponentControlsMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            if (battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx))) {
                return true;
            }
        }
        return false;
    }

    private boolean opponentControlsNoMatchingPermanent(GameData gameData, ConditionContext ctx,
                                                         PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        Boolean layeredResult = gameQueryService.withQueryScope(gameData,
                () -> opponentControlsNoMatchingPermanentUnscoped(gameData, ctx, filter));
        return layeredResult != null
                ? layeredResult
                : opponentControlsNoMatchingPermanentUnscoped(gameData, ctx, filter);
    }

    private boolean opponentControlsNoMatchingPermanentUnscoped(GameData gameData, ConditionContext ctx,
                                                                 PermanentPredicate filter) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null
                    || battlefield.stream().noneMatch(p -> matchesPermanent(gameData, p, filter, ctx))) {
                return true;
            }
        }
        return false;
    }

    private boolean opponentControlsAtLeastMatchingPermanents(GameData gameData, ConditionContext ctx,
                                                               int minCount, PermanentPredicate filter) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            long count = battlefield.stream()
                    .filter(p -> matchesPermanent(gameData, p, filter, ctx))
                    .count();
            if (count >= minCount) return true;
        }
        return false;
    }

    private boolean opponentCastMatchingSpellThisTurn(GameData gameData, ConditionContext ctx, CardPredicate filter) {
        if (ctx.controllerId() == null) {
            return false;
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            if (gameQueryService.hasControllerCastAnotherSpellThisTurn(gameData, playerId, null, filter)) {
                return true;
            }
        }
        return false;
    }

    private boolean opponentCastThreeOrMoreSpellsThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(ctx.controllerId()))
                .anyMatch(playerId -> gameData.getSpellsCastThisTurnCount(playerId) >= 3);
    }

    private boolean opponentCastTwoOrMoreSpellsThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(ctx.controllerId()))
                .anyMatch(playerId -> gameData.getSpellsCastThisTurnCount(playerId) >= 2);
    }

    private boolean opponentPutThreeOrMoreCardsIntoGraveyardThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(ctx.controllerId()))
                .anyMatch(playerId -> ZoneMoveHistory.countArrivals(gameData.turnHistory(), playerId,
                        Zone.GRAVEYARD, move -> true) >= 3);
    }

    private boolean opponentPermanentEnteredThisTurn(GameData gameData, ConditionContext ctx,
                                                       OpponentPermanentEnteredThisTurn condition) {
        if (ctx.controllerId() == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            long count = EntryHistory.cardsEnteredUnder(gameData.turnHistory(), playerId)
                    .stream()
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(
                            card, condition.predicate(), null, gameData))
                    .count();
            if (count >= condition.minCount()) return true;
        }
        return false;
    }

    private boolean anyPlayerControlsMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        Boolean layeredResult = gameQueryService.withQueryScope(gameData,
                () -> anyPlayerControlsMatchingPermanentUnscoped(gameData, ctx, filter));
        return layeredResult != null
                ? layeredResult
                : anyPlayerControlsMatchingPermanentUnscoped(gameData, ctx, filter);
    }

    private boolean anyPlayerControlsMatchingPermanentUnscoped(GameData gameData, ConditionContext ctx,
                                                               PermanentPredicate filter) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            if (battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx))) {
                return true;
            }
        }
        return false;
    }

    private long countMatchingPermanentsOnBattlefield(GameData gameData, ConditionContext ctx,
                                                      PermanentPredicate filter, boolean excludeSource) {
        Long layeredResult = gameQueryService.withQueryScope(gameData,
                () -> countMatchingPermanentsOnBattlefieldUnscoped(gameData, ctx, filter, excludeSource));
        return layeredResult != null
                ? layeredResult
                : countMatchingPermanentsOnBattlefieldUnscoped(gameData, ctx, filter, excludeSource);
    }

    private long countMatchingPermanentsOnBattlefieldUnscoped(GameData gameData, ConditionContext ctx,
                                                              PermanentPredicate filter, boolean excludeSource) {
        long count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if ((!excludeSource || !isSource(permanent, ctx))
                        && matchesPermanent(gameData, permanent, filter, ctx)) {
                    count += countContribution(gameData, permanent, filter);
                }
            }
        }
        return count;
    }

    private boolean anyPlayerControlsNoMatchingPermanent(GameData gameData, ConditionContext ctx,
                                                         PermanentPredicate filter) {
        Boolean layeredResult = gameQueryService.withQueryScope(gameData,
                () -> anyPlayerControlsNoMatchingPermanentUnscoped(gameData, ctx, filter));
        return layeredResult != null
                ? layeredResult
                : anyPlayerControlsNoMatchingPermanentUnscoped(gameData, ctx, filter);
    }

    private boolean anyPlayerControlsNoMatchingPermanentUnscoped(GameData gameData, ConditionContext ctx,
                                                                 PermanentPredicate filter) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null
                    || battlefield.stream().noneMatch(p -> matchesPermanent(gameData, p, filter, ctx))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The defending player a condition of an attacking creature names (CR 508.5, 802.2a): the player the attack it is
     * judged for is aimed at ({@link ConditionContext#withAttackedTargetId}: an attack trigger's event, or the target an
     * attack restriction is checked against), else the one the source creature is attacking, the attacked
     * planeswalker's controller or battle's protector. Once that permanent has left combat or the battlefield, it is the
     * player the resolving ability recorded as it triggered (CR 508.5, 608.2h). With neither (an activation condition
     * of a creature that isn't attacking, Kjeldoran Guard), it is the active player's first opponent.
     */
    private UUID defendingPlayer(GameData gameData, ConditionContext ctx) {
        UUID attacked = ctx.attackedTargetId();
        if (attacked == null && ctx.sourcePermanent() != null && ctx.sourcePermanent().isAttacking()) {
            attacked = ctx.sourcePermanent().getAttackTarget();
        }
        if (attacked != null) {
            StackEntry resolving = ctx.resolvingEntry();
            if (resolving != null && resolving.getDefendingPlayerId() != null
                    && attacked.equals(resolving.getAttackedTargetId())) {
                return resolving.getDefendingPlayerId();
            }
            return gameQueryService.defendingPlayerOfAttackTarget(gameData, attacked);
        }
        UUID attackingPlayerId = gameData.activePlayerId != null ? gameData.activePlayerId : ctx.controllerId();
        return attackingPlayerId == null ? null : gameQueryService.getOpponentId(gameData, attackingPlayerId);
    }

    private boolean defendingPlayerControlsMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        UUID defendingPlayerId = defendingPlayer(gameData, ctx);
        if (defendingPlayerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(defendingPlayerId);
        if (battlefield == null) return false;
        return battlefield.stream().anyMatch(p -> matchesPermanent(gameData, p, filter, ctx));
    }

    private boolean defendingPlayerHandAtMost(GameData gameData, ConditionContext ctx, int threshold) {
        if (ctx.controllerId() == null) return false;
        UUID defendingPlayerId = defendingPlayer(gameData, ctx);
        return defendingPlayerId != null && countCardsInHand(gameData, defendingPlayerId) <= threshold;
    }

    private boolean defendingPlayerHasMoreCardsInHandThanController(GameData gameData,
                                                                     ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        UUID defendingPlayerId = defendingPlayer(gameData, ctx);
        return defendingPlayerId != null
                && countCardsInHand(gameData, defendingPlayerId) > countCardsInHand(gameData, ctx.controllerId());
    }

    private boolean defendingPlayerControlsMoreLandsThanController(GameData gameData,
                                                                    ConditionContext ctx) {
        if (ctx.controllerId() == null
                || ctx.attackedTargetId() == null && (ctx.sourcePermanent() == null
                || ctx.sourcePermanent().getAttackTarget() == null)) {
            return false;
        }
        UUID defendingPlayerId = defendingPlayer(gameData, ctx);
        return defendingPlayerId != null
                && gameQueryService.controlsMoreLandsThan(gameData, defendingPlayerId, ctx.controllerId());
    }

    private long countControlledMatchingPermanents(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        long count = 0;
        for (Permanent permanent : battlefield) {
            if (matchesPermanent(gameData, permanent, filter, ctx)) {
                count += countContribution(gameData, permanent, filter);
            }
        }
        return count;
    }

    private static boolean isPrime(int number) {
        if (number < 2) return false;
        for (int divisor = 2; divisor * divisor <= number; divisor++) {
            if (number % divisor == 0) return false;
        }
        return true;
    }

    private boolean controlsCreaturesSharingCreatureType(GameData gameData, ConditionContext ctx, int minimum) {
        return gameQueryService.controlsCreaturesSharingCreatureType(gameData, ctx.controllerId(), minimum);
    }

    /**
     * Counts the DISTINCT names among the controller's permanents matching the filter — "four or
     * more Demons with different names" is satisfied by four differently named Demons, not by four
     * copies of one Demon.
     */
    private long countControlledMatchingPermanentNames(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        return CardNames.mostDifferent(battlefield.stream()
                .filter(p -> matchesPermanent(gameData, p, filter, ctx))
                .map(p -> gameQueryService.namesOf(gameData, p))
                .toList());
    }

    private long countDistinctUnlockedRoomNames(GameData gameData, java.util.UUID controllerId) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;

        Set<String> names = new HashSet<>();
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.ROOM)) continue;
            names.addAll(RoomNameSupport.unlockedDoorNames(permanent));
        }
        return names.size();
    }

    private long countUnlockedRoomDoors(GameData gameData, java.util.UUID controllerId) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;

        long count = 0;
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.ROOM)) continue;
            if (permanent.isRoomDoorUnlocked(0)) count++;
            if (permanent.isRoomDoorUnlocked(1)) count++;
        }
        return count;
    }

    private long controlledCreatureCounterKinds(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        Set<CounterType> counterKinds = EnumSet.noneOf(CounterType.class);
        for (Permanent permanent : battlefield) {
            boolean creature = GameQueryService.isStaticEvaluationActive()
                    ? predicateEvaluationService.matchesStaticLeaf(permanent, CREATURE_FILTER)
                    : gameQueryService.isCreature(gameData, permanent);
            if (creature) {
                permanent.getCounters().forEach((counterType, count) -> {
                    if (count > 0) counterKinds.add(counterType);
                });
            }
        }
        return counterKinds.size();
    }

    private long controlledCreatureCounterCount(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        return battlefield.stream()
                .filter(permanent -> isCreatureForCondition(gameData, permanent))
                .mapToLong(permanent -> permanent.getCounters().values().stream()
                        .mapToLong(Integer::longValue)
                        .sum())
                .sum();
    }

    private long controlledPermanentCounterTotal(GameData gameData, ConditionContext ctx,
                                                  CounterType counterType, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        return battlefield.stream()
                .filter(permanent -> matchesPermanent(gameData, permanent, filter, ctx))
                .mapToLong(permanent -> counterType == CounterType.ANY
                        ? permanent.getCounters().values().stream().mapToLong(Integer::longValue).sum()
                        : permanent.getCounterCount(counterType))
                .sum();
    }

    private long countOtherControlledMatchingPermanents(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        long count = 0;
        for (Permanent permanent : battlefield) {
            if (!isSource(permanent, ctx) && matchesPermanent(gameData, permanent, filter, ctx)) {
                count += countContribution(gameData, permanent, filter);
            }
        }
        return count;
    }

    private long countOtherThanTriggeringControlledMatchingPermanents(GameData gameData, ConditionContext ctx,
                                                                       PermanentPredicate filter) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        long count = 0;
        for (Permanent permanent : battlefield) {
            if ((ctx.triggeringPermanentId() == null
                    || !permanent.getId().equals(ctx.triggeringPermanentId()))
                    && matchesPermanent(gameData, permanent, filter, ctx)) {
                count += countContribution(gameData, permanent, filter);
            }
        }
        return count;
    }

    private int countContribution(GameData gameData, Permanent permanent, PermanentPredicate filter) {
        return CreatureCountSupport.countsCreatures(filter)
                ? CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService) : 1;
    }

    private boolean noOtherMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return true;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return true;
        return battlefield.stream()
                .noneMatch(p -> !isSource(p, ctx) && matchesPermanent(gameData, p, filter, ctx));
    }

    /**
     * True when the controller of the permanent the source is attached to controls no other
     * matching permanent (Predator's Gambit). Not met while the source isn't attached.
     */
    private boolean attachedPermanentControllerControlsNoOther(GameData gameData, ConditionContext ctx,
                                                               PermanentPredicate filter) {
        Permanent source = sourcePermanent(gameData, ctx);
        if (source == null || !source.isAttached()) return false;
        UUID attachedToId = source.getAttachedTo();
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            if (battlefield.stream().noneMatch(p -> p.getId().equals(attachedToId))) continue;
            return battlefield.stream()
                    .noneMatch(p -> !p.getId().equals(attachedToId) && matchesPermanent(gameData, p, filter, ctx));
        }
        return false;
    }

    private int countMatchingGraveyardCards(GameData gameData, ConditionContext ctx, CardPredicate filter) {
        if (ctx.controllerId() == null) return 0;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null) return 0;
        int count = 0;
        for (Card card : graveyard) {
            if (card.isToken() || gameData.graveyardLookBackExcludedCardIds.contains(card.getId())) continue;
            boolean matches = GameQueryService.isStaticEvaluationActive()
                    ? predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData)
                    : filter == null || predicateEvaluationService.matchesCardPredicate(card, filter,
                            null, gameData, ctx.controllerId());
            if (matches) count++;
        }
        return count;
    }

    private boolean ownsCardInAllZones(GameData gameData, ConditionContext ctx, CardPredicate filter) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        if (!containsMatchingNontokenCard(gameData.playerHands.get(controllerId), gameData, ctx, filter)
                || !containsMatchingNontokenCard(gameData.playerGraveyards.get(controllerId), gameData, ctx, filter)) {
            return false;
        }

        boolean ownsMatchingCardInExile;
        synchronized (gameData.exiledCards) {
            ownsMatchingCardInExile = gameData.exiledCards.stream()
                    .filter(entry -> controllerId.equals(entry.ownerId()) && !entry.faceDown())
                    .map(ExiledCardEntry::card)
                    .anyMatch(card -> isMatchingNontokenCard(gameData, ctx, card, filter));
        }
        if (!ownsMatchingCardInExile) return false;

        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.getCard().isToken() || permanent.isFaceDown()
                        || !isMatchingCard(gameData, ctx, permanent.getCard(), filter)) {
                    continue;
                }
                UUID ownerId = gameData.stolenCreatures.getOrDefault(permanent.getId(), playerId);
                if (controllerId.equals(ownerId)) return true;
            }
        }
        return false;
    }

    private boolean containsMatchingNontokenCard(List<Card> cards, GameData gameData,
                                                  ConditionContext ctx, CardPredicate filter) {
        return cards != null && cards.stream()
                .anyMatch(card -> isMatchingNontokenCard(gameData, ctx, card, filter));
    }

    private boolean isMatchingNontokenCard(GameData gameData, ConditionContext ctx,
                                           Card card, CardPredicate filter) {
        return !card.isToken() && isMatchingCard(gameData, ctx, card, filter);
    }

    private boolean isMatchingCard(GameData gameData, ConditionContext ctx,
                                   Card card, CardPredicate filter) {
        UUID sourceCardId = ctx.sourceCard() != null
                ? ctx.sourceCard().getId()
                : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getOriginalCard().getId();
        return GameQueryService.isStaticEvaluationActive()
                ? predicateEvaluationService.matchesCardPredicate(card, filter, sourceCardId, gameData)
                : predicateEvaluationService.matchesCardPredicate(
                        card, filter, sourceCardId, gameData, ctx.controllerId());
    }

    private int countColorsAmongControlledPermanents(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
        for (Permanent permanent : battlefield) {
            colors.addAll(GameQueryService.isStaticEvaluationActive()
                    ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                    : gameQueryService.getEffectiveColors(gameData, permanent));
        }
        return colors.size();
    }

    private int countCardTypesAmongControlledPermanentsAndGraveyard(
            GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return 0;
        Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield != null) {
            for (Permanent permanent : battlefield) {
                cardTypes.addAll(gameQueryService.getEffectiveCardTypes(gameData, permanent));
            }
        }
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard != null) {
            for (Card card : graveyard) {
                if (card.isToken()) continue;
                if (card.getType() != null) cardTypes.add(card.getType());
                cardTypes.addAll(card.getAdditionalTypes());
            }
        }
        return cardTypes.size();
    }

    /** The permanent {@code permanentId} names on the battlefield, else as it last existed there (see below). */
    private Permanent permanentOrLastKnown(GameData gameData, UUID permanentId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        return permanent != null ? permanent : lastKnownPermanent(gameData, permanentId);
    }

    /**
     * The permanent {@code permanentId} named as it last existed on the battlefield (CR 608.2h), or {@code null}: its
     * departure snapshot with its layered characteristics (a Soldier through Maskwood Nexus, an artifact through
     * Liquimetal Coating, snow from Rimefeather Owl), since its layer state is gone; a snapshot taken without them as
     * it is.
     */
    public static Permanent lastKnownPermanent(GameData gameData, UUID permanentId) {
        Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> permanentId.equals(snapshot.getId()))
                .findFirst().orElse(null);
        if (departed == null || departed.getLastKnownCard() == null) {
            return departed;
        }
        Permanent lastKnown = new Permanent(departed);
        lastKnown.setCard(departed.getLastKnownCard());
        return lastKnown;
    }

    private boolean targetToughnessAtMostControllerGraveyardCount(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        int graveyardSize = graveyard == null ? 0 : (int) graveyard.stream().filter(card -> !card.isToken()).count();
        return gameQueryService.getEffectiveToughness(gameData, target) <= graveyardSize;
    }

    private boolean targetManaValueAtMostControllerGraveyardCount(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        int graveyardSize = graveyard == null ? 0 : (int) graveyard.stream().filter(card -> !card.isToken()).count();
        return gameQueryService.getPermanentManaValue(gameData, target) <= graveyardSize;
    }

    private boolean targetGraveyardCardManaValueAtMost(GameData gameData, ConditionContext ctx, int maxManaValue) {
        Card target = ctx.targetId() == null
                ? null
                : gameQueryService.findCardInGraveyardById(gameData, ctx.targetId());
        return target != null && gameData.manaValueOf(target) <= maxManaValue;
    }

    /**
     * The graveyard target of the resolving entry whose step results {@code ctx} reads: its target, or the one card a
     * triggered ability targets in a graveyard (kept among its target cards), compared with the step's amount.
     */
    private boolean targetGraveyardCardManaValueEqualsStepAmount(GameData gameData, ConditionContext ctx,
                                                                 StepKind kind) {
        if (ctx.resolutionResults() == null) {
            return false;
        }
        UUID targetId = ctx.targetId();
        StackEntry resolving = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
        if (targetId == null && resolving != null && resolving.getResolutionResults() == ctx.resolutionResults()
                && resolving.getTargetCardIds().size() == 1) {
            targetId = resolving.getTargetCardIds().getFirst();
        }
        Card target = targetId == null ? null : gameQueryService.findCardInGraveyardById(gameData, targetId);
        return target != null && gameData.manaValueOf(target) == ctx.resolutionResults().outcome(kind).amount();
    }

    private boolean targetGraveyardCardMatches(GameData gameData, ConditionContext ctx,
                                               TargetGraveyardCardMatches condition) {
        Card target = ctx.targetId() == null
                ? null
                : gameQueryService.findCardInGraveyardById(gameData, ctx.targetId());
        UUID sourceCardId = ctx.sourceCard() != null ? ctx.sourceCard().getId() : null;
        return target != null && predicateEvaluationService.matchesCardPredicate(
                target, condition.filter(), sourceCardId, gameData, ctx.controllerId());
    }

    private boolean targetGraveyardCardManaValueAtLeast(GameData gameData, ConditionContext ctx, int minManaValue) {
        Card target = ctx.targetId() == null
                ? null
                : gameQueryService.findCardInGraveyardById(gameData, ctx.targetId());
        return target != null && gameData.manaValueOf(target) >= minManaValue;
    }

    /**
     * Counts cards matching the condition's filter positioned above the source card in its
     * controller's (ordered) graveyard. The graveyard is a list where later indices are higher
     * on the pile; "above" therefore means a strictly greater index than the source card.
     */
    private int countCardsAboveSelfInGraveyard(GameData gameData, ConditionContext ctx, CardsAboveSelfInGraveyard c) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return 0;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null) return 0;
        int selfIndex = -1;
        for (int i = 0; i < graveyard.size(); i++) {
            if (graveyard.get(i).getId().equals(ctx.sourceCard().getId())) {
                selfIndex = i;
                break;
            }
        }
        if (selfIndex < 0) return 0;
        int count = 0;
        for (int i = selfIndex + 1; i < graveyard.size(); i++) {
            Card above = graveyard.get(i);
            if (above.isToken()) continue;
            if (c.filter() == null
                    || predicateEvaluationService.matchesCardPredicate(above, c.filter(), null, gameData, ctx.controllerId())) {
                count++;
            }
        }
        return count;
    }

    /**
     * Checks whether the card immediately above the source card in its controller's (ordered)
     * graveyard matches the condition's filter. Later indices are higher on the pile, so "directly
     * above" is exactly index {@code selfIndex + 1}.
     */
    private boolean matchesCardDirectlyAboveSelfInGraveyard(GameData gameData, ConditionContext ctx,
                                                            CardDirectlyAboveSelfInGraveyard c) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null) return false;
        int selfIndex = -1;
        for (int i = 0; i < graveyard.size(); i++) {
            if (graveyard.get(i).getId().equals(ctx.sourceCard().getId())) {
                selfIndex = i;
                break;
            }
        }
        if (selfIndex < 0 || selfIndex + 1 >= graveyard.size()) return false;
        Card above = graveyard.get(selfIndex + 1);
        return c.filter() == null
                || predicateEvaluationService.matchesCardPredicate(above, c.filter(), null, gameData, ctx.controllerId());
    }

    private boolean sourceDidntAttackThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null) return true;
        Permanent source = sourcePermanent(gameData, ctx);
        if (source == null) return false;
        return !source.isAttackedThisTurn();
    }

    /**
     * True if the creature the source Aura is attached to didn't attack this turn. Used by
     * Aggression's end-step trigger, which checks the enchanted creature rather than the source.
     */
    private boolean enchantedCreatureDidntAttackThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.targetId() != null) {
            Permanent enchanted = gameQueryService.findPermanentById(gameData, ctx.targetId());
            // A creature that attacked never got its end-step trigger, so one that has since left
            // the battlefield did not attack (Insubordination keeps damaging its former controller).
            return enchanted == null || !enchanted.isAttackedThisTurn();
        }
        Permanent aura = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (aura == null || !aura.isAttached()) return false;
        Permanent enchanted = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) return false;
        return !enchanted.isAttackedThisTurn();
    }

    private boolean enchantedCreaturePowerAtLeast(GameData gameData, ConditionContext ctx, int threshold) {
        Permanent aura = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (aura == null) aura = ctx.sourcePermanent();
        if (aura == null || !aura.isAttached()) return false;
        Permanent enchanted = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) return false;
        return gameQueryService.getEffectivePower(gameData, enchanted) >= threshold;
    }

    /**
     * Whether the permanent the source is attached to matches {@code filter}. An ability about that permanent ("whenever
     * equipped creature attacks … if that creature is legendary") reads the one it triggered on, as it is or, once it has
     * left the battlefield, as it last existed (CR 608.2h), whatever the source is attached to by then.
     */
    private boolean enchantedPermanentMatches(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        StackEntry entry = ctx.resolvingEntry();
        Permanent thatPermanent = entry == null ? null : entry.getAttachedPermanentSnapshot();
        if (thatPermanent != null && thatPermanent.getId().equals(entry.getTriggeringPermanentId())) {
            Permanent live = gameQueryService.findPermanentById(gameData, thatPermanent.getId());
            if (live != null) {
                return matchesPermanent(gameData, live, filter, ctx);
            }
            Permanent lastKnown = new Permanent(thatPermanent);
            if (entry.getTriggeringPermanentLastKnownCard() != null) {
                lastKnown.setCard(entry.getTriggeringPermanentLastKnownCard());
            }
            return matchesPermanent(gameData, lastKnown, filter, ctx);
        }
        Permanent aura = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        if (ctx.triggeringPermanentId() != null && ctx.sourcePermanent() != null) {
            aura = ctx.sourcePermanent();
        }
        if (aura == null) {
            aura = ctx.sourcePermanent();
        }
        if (aura == null || !aura.isAttached()) return false;
        // The creature the source was attached to as the ability triggered, not the trigger event's permanent: a
        // death trigger's triggering permanent is the creature that died (Blade of the Bloodchief's "if equipped
        // creature is a Vampire").
        Permanent enchanted = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) return false;
        return matchesPermanent(gameData, enchanted, filter, ctx);
    }

    private long countAttackingCreatures(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        return battlefield.stream().filter(Permanent::isAttacking).count();
    }

    private boolean creatureAttackingAndCreatureBlocking(GameData gameData) {
        boolean creatureAttacking = gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent) && permanent.isAttacking());
        boolean creatureBlocking = gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent) && permanent.isBlocking());
        return creatureAttacking && creatureBlocking;
    }

    private boolean attacksPlayerAlone(GameData gameData, ConditionContext ctx) {
        Permanent attacker = ctx.triggeringPermanentId() == null
                ? ctx.sourcePermanent()
                : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
        if (attacker == null || !attacker.isAttacking()) return false;

        UUID attackedPlayerId = attacker.getAttackTarget();
        if (attackedPlayerId == null || !gameData.playerIds.contains(attackedPlayerId)) return false;

        long attackersAtPlayer = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.isAttacking() && attackedPlayerId.equals(permanent.getAttackTarget())) {
                    attackersAtPlayer++;
                }
            }
        }
        return attackersAtPlayer == 1;
    }

    private int totalPowerOfAttackingCreatures(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        return battlefield.stream()
                .filter(Permanent::isAttacking)
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .mapToInt(permanent -> gameQueryService.getEffectivePower(gameData, permanent))
                .sum();
    }

    private long countAttackingCreaturesOfSubtype(GameData gameData, UUID controllerId, CardSubtype subtype) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        return battlefield.stream()
                .filter(Permanent::isAttacking)
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> gameQueryService.effectiveCreatureSubtypes(gameData, p).contains(subtype))
                .count();
    }

    /**
     * True if any creature is attacking {@code playerId} themselves (the attack target is the
     * player, not a planeswalker they control). Qasali Ambusher's "a creature is attacking you".
     */
    private boolean creatureAttackingPlayer(GameData gameData, UUID playerId) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (perm.isAttacking() && playerId.equals(perm.getAttackTarget())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasMatchingAttacker(GameData gameData, ConditionContext ctx, PermanentPredicate predicate) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream()
                .filter(Permanent::isAttacking)
                .filter(p -> attackTargetMatchesContext(gameData, battlefield, ctx, p))
                .anyMatch(p -> matchesPermanent(gameData, p, predicate, ctx));
    }

    private long countMatchingAttackers(GameData gameData, ConditionContext ctx,
                                        PermanentPredicate predicate) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        return battlefield.stream()
                .filter(Permanent::isAttacking)
                .filter(p -> attackTargetMatchesContext(gameData, battlefield, ctx, p))
                .filter(p -> matchesPermanent(gameData, p, predicate, ctx))
                .count();
    }

    /**
     * Restricts attackers to those aimed at the context's target when it is a player or a permanent
     * (a planeswalker) that one of the controller's creatures is attacking; any other target leaves
     * the attacking group unrestricted.
     */
    private static boolean attackTargetMatchesContext(GameData gameData, List<Permanent> battlefield,
                                                      ConditionContext ctx, Permanent attacker) {
        UUID targetId = ctx.targetId();
        if (targetId == null) return true;
        boolean targetIsDefender = gameData.playerIds.contains(targetId)
                || battlefield.stream().anyMatch(p -> p.isAttacking() && targetId.equals(p.getAttackTarget()));
        return !targetIsDefender || targetId.equals(attacker.getAttackTarget());
    }

    private long countOpponentAttackingCreatures(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null || controllerId.equals(attackingPlayerId)) {
            return 0;
        }

        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (attackers == null) return 0;

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .filter(attacker -> gameQueryService.isCreature(gameData, attacker))
                .count();
    }

    /**
     * Counts the declared attackers that left the battlefield after the attack was declared, using their
     * last known attack target (for example Mangara, the Diplomat's ruling on attackers that die while the
     * trigger is on the stack). Attackers that are still on the battlefield, including phased-out ones, are
     * judged by their current status instead and are not counted here.
     */
    public long countDepartedDeclaredAttackersAtController(GameData gameData, ConditionContext ctx,
                                                           boolean includePlaneswalkers,
                                                           List<Permanent> declaredAttackerSnapshots) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null || declaredAttackerSnapshots == null || declaredAttackerSnapshots.isEmpty()) {
            return 0;
        }
        Set<UUID> remaining = new HashSet<>();
        gameData.forEachPermanent((owner, permanent) -> remaining.add(permanent.getId()));
        gameData.phasedOutPermanents.values().forEach(list -> list.forEach(p -> remaining.add(p.getId())));
        Set<UUID> controlledPlaneswalkerIds = includePlaneswalkers
                ? gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                        .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                        .map(Permanent::getId)
                        .collect(java.util.stream.Collectors.toSet())
                : Set.of();
        return declaredAttackerSnapshots.stream()
                .filter(snapshot -> !remaining.contains(snapshot.getId()))
                .filter(snapshot -> controllerId.equals(snapshot.getAttackTarget())
                        || controlledPlaneswalkerIds.contains(snapshot.getAttackTarget()))
                .count();
    }

    private long countOpponentAttackersAtControllerOrPlaneswalkers(GameData gameData,
                                                                    ConditionContext ctx,
                                                                    boolean includePlaneswalkers) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null || controllerId.equals(attackingPlayerId)) {
            return 0;
        }

        List<Permanent> controlledPermanents = gameData.playerBattlefields.get(controllerId);
        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (controlledPermanents == null || attackers == null) return 0;

        Set<UUID> controlledPlaneswalkerIds = includePlaneswalkers
                ? controlledPermanents.stream()
                        .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                        .map(Permanent::getId)
                        .collect(java.util.stream.Collectors.toSet())
                : Set.of();

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .filter(attacker -> controllerId.equals(attacker.getAttackTarget())
                        || controlledPlaneswalkerIds.contains(attacker.getAttackTarget()))
                .count();
    }

    private boolean attacksEnchantedPlayer(GameData gameData, ConditionContext ctx) {
        Permanent source = ctx.sourcePermanent() != null
                ? ctx.sourcePermanent() : sourcePermanent(gameData, ctx);
        UUID attackingPlayerId = ctx.targetId();
        if (source == null || source.getAttachedTo() == null
                || attackingPlayerId == null
                || !gameData.playerIds.contains(attackingPlayerId)
                || !gameData.playerIds.contains(source.getAttachedTo())) {
            return false;
        }

        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (attackers == null) return false;

        UUID enchantedPlayerId = source.getAttachedTo();
        return attackers.stream()
                .filter(Permanent::isAttacking)
                .filter(attacker -> isCreatureForCondition(gameData, attacker))
                .anyMatch(attacker -> enchantedPlayerId.equals(attacker.getAttackTarget()));
    }

    private boolean controllerAndEnchantedPlayerAttackEachOther(GameData gameData, ConditionContext ctx) {
        Permanent source = sourcePermanent(gameData, ctx);
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (source == null || source.getAttachedTo() == null || controllerId == null
                || attackingPlayerId == null || controllerId.equals(source.getAttachedTo())
                || (!controllerId.equals(attackingPlayerId) && !source.getAttachedTo().equals(attackingPlayerId))) {
            return false;
        }

        UUID defendingPlayerId = controllerId.equals(attackingPlayerId)
                ? source.getAttachedTo() : controllerId;
        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (attackers == null) return false;

        Set<UUID> defendingPlaneswalkers = gameData.playerBattlefields
                .getOrDefault(defendingPlayerId, List.of())
                .stream()
                .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                .map(Permanent::getId)
                .collect(java.util.stream.Collectors.toSet());

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .map(Permanent::getAttackTarget)
                .anyMatch(targetId -> defendingPlayerId.equals(targetId)
                        || defendingPlaneswalkers.contains(targetId));
    }

    private boolean opponentAttacksPlaneswalker(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null || controllerId.equals(attackingPlayerId)) {
            return false;
        }

        List<Permanent> controlledPermanents = gameData.playerBattlefields.get(controllerId);
        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (controlledPermanents == null || attackers == null) return false;

        Set<UUID> controlledPlaneswalkerIds = controlledPermanents.stream()
                .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                .map(Permanent::getId)
                .collect(java.util.stream.Collectors.toSet());

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .anyMatch(attacker -> controlledPlaneswalkerIds.contains(attacker.getAttackTarget()));
    }

    private boolean playerAttacksOneOrMoreOfYourOpponents(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null) {
            return false;
        }

        return gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of()).stream()
                .filter(Permanent::isAttacking)
                .map(Permanent::getAttackTarget)
                .filter(gameData.playerIds::contains)
                .anyMatch(targetId -> !controllerId.equals(targetId));
    }

    /**
     * Whether a creature attacking the attack trigger's attacked target ({@link #attackedTarget}) has power or toughness
     * equal to the source's chosen number: "if any of those creatures have power or toughness equal to the chosen
     * number" (Squall, Gunblade Duelist), as the ability triggers and again as it resolves (CR 603.4).
     */
    private boolean attackersHaveSourceChosenNumber(GameData gameData, ConditionContext ctx) {
        UUID attackedTargetId = attackedTarget(ctx);
        Permanent source = ctx.sourcePermanent();
        if (attackedTargetId == null || source == null) {
            return false;
        }
        Integer chosenNumber = sourceChoices(source, ctx).number();
        if (chosenNumber == null) {
            return false;
        }
        return gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .filter(Permanent::isAttacking)
                .filter(attacker -> attackedTargetId.equals(attacker.getAttackTarget()))
                .anyMatch(attacker -> gameQueryService.getEffectivePower(gameData, attacker) == chosenNumber
                        || gameQueryService.getEffectiveToughness(gameData, attacker) == chosenNumber);
    }

    /**
     * The player, planeswalker or battle an attack trigger's event was aimed at: the context's attacked target where the
     * collector or the resolving entry gives one ({@link ConditionContext#withAttackedTargetId}), else its target, which
     * the attack collectors set to the attack target as the ability triggers.
     */
    private static UUID attackedTarget(ConditionContext ctx) {
        return ctx.attackedTargetId() != null ? ctx.attackedTargetId() : ctx.targetId();
    }

    private boolean attackedPlayerPoisoned(GameData gameData, ConditionContext ctx) {
        UUID attackingPlayerId = ctx.targetId();
        if (attackingPlayerId == null) {
            return false;
        }

        return gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of()).stream()
                .filter(Permanent::isAttacking)
                .map(Permanent::getAttackTarget)
                .filter(gameData.playerIds::contains)
                .anyMatch(targetId -> gameData.playerPoisonCounters.getOrDefault(targetId, 0) > 0);
    }

    private boolean playerAttacksNotController(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null) {
            return false;
        }

        return gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of()).stream()
                .filter(Permanent::isAttacking)
                .noneMatch(attacker -> controllerId.equals(attacker.getAttackTarget()));
    }

    private boolean controlsMatchingPermanentsWithSameName(GameData gameData, ConditionContext ctx,
                                                            int minimum, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;

        return CardNames.oneNameGroup(minimum, List.of(), battlefield.stream()
                .filter(permanent -> matchesPermanent(gameData, permanent, filter, ctx))
                .map(permanent -> gameQueryService.namesOf(gameData, permanent))
                .toList());
    }

    private boolean canBeholdSubtype(GameData gameData, UUID controllerId, CardSubtype subtype) {
        if (controllerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(controllerId, List.of());
        if (battlefield.stream().anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                gameData, permanent, new PermanentHasSubtypePredicate(subtype)))) {
            return true;
        }
        return gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                        card, new CardSubtypePredicate(subtype), card.getId(), gameData));
    }

    /**
     * True when every controlled permanent matching {@code filter} is attacking (vacuous if none match).
     */
    private boolean allMatchingCreaturesAttack(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return true;
        return battlefield.stream()
                .filter(p -> matchesPermanent(gameData, p, filter, ctx))
                .allMatch(Permanent::isAttacking);
    }

    private boolean noPlayerHasCardsInHand(GameData gameData) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> hand = gameData.playerHands.get(playerId);
            if (hand != null && !hand.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Total permanents on the battlefield across every player. */
    private int totalPermanentCount(GameData gameData) {
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                count += battlefield.size();
            }
        }
        return count;
    }

    private boolean noSpellsCastLastTurn(GameData gameData) {
        if (gameData.spellsCastLastTurn.isEmpty()) return true;
        return gameData.spellsCastLastTurn.values().stream().mapToInt(Integer::intValue).sum() == 0;
    }

    private boolean isDefendingPlayerPoisoned(GameData gameData, UUID defendingPlayerId) {
        if (defendingPlayerId == null) return false;
        return gameData.playerPoisonCounters.getOrDefault(defendingPlayerId, 0) > 0;
    }

    private boolean isAnyOpponentHandEmpty(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            List<Card> hand = gameData.playerHands.get(playerId);
            if (hand == null || hand.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean isAnyOpponentPoisoned(GameData gameData, UUID controllerId, int minimumPoisonCounters) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(controllerId)
                    && gameData.playerPoisonCounters.getOrDefault(playerId, 0) >= minimumPoisonCounters) {
                return true;
            }
        }
        return false;
    }

    /** Whether a player other than {@code controllerId} was dealt combat damage this turn. */
    private boolean wasAnyOpponentDealtCombatDamageThisTurn(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                .and(DamageHistory.toPlayerOtherThan(controllerId)));
    }

    private boolean wasAnyOpponentDealtDamageThisTurn(GameData gameData, UUID controllerId, int minimumAmount) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            int dealt = DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPlayer(playerId));
            if (dealt >= Math.max(1, minimumAmount)) {
                return true;
            }
        }
        return false;
    }

    private boolean opponentWasDealtCombatDamageByLegendaryCreatureThisTurn(GameData gameData,
                                                                              UUID controllerId) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            boolean legendarySourceDealtDamage = DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                    .and(DamageHistory.toPlayer(playerId)).and(DamageHistory.byCreature())
                    .and(damage -> gameData.supertypesOf(damage.source().card()).contains(CardSupertype.LEGENDARY)));
            if (legendarySourceDealtDamage) return true;
        }
        return false;
    }

    private boolean opponentDrewAtLeastCardsThisTurn(GameData gameData, UUID controllerId, int minimum) {
        if (controllerId == null) return false;
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(controllerId))
                .anyMatch(playerId -> LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId) >= minimum);
    }

    /**
     * True if the source permanent dealt damage to an opponent of its current controller this
     * turn (Whirling Dervish). Reads the per-source damage-to-players tracking and treats any
     * damaged player other than the source's current controller as an opponent.
     */
    private boolean sourceDealtDamageToOpponentThisTurn(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null || ctx.controllerId() == null) return false;
        return gameData.orderedPlayerIds.stream().anyMatch(playerId -> !playerId.equals(ctx.controllerId())
                && DamageHistory.any(gameData.turnHistory(), DamageHistory.by(ctx.sourcePermanentId())
                        .and(DamageHistory.toPlayer(playerId))));
    }

    private boolean didAnyOpponentLoseLifeThisTurn(GameData gameData, UUID controllerId, int minimumAmount) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            int lost = LifeHistory.lifeLost(gameData.turnHistory(), playerId);
            if (lost >= Math.max(1, minimumAmount)) {
                return true;
            }
        }
        return false;
    }

    private long countCreatureDamageSourcesToPlayer(GameData gameData, UUID playerId) {
        if (playerId == null) return 0;
        return DamageHistory.sources(gameData.turnHistory(), DamageHistory.toPlayer(playerId)
                .and(DamageHistory.byPermanent()).and(DamageHistory.byCreature())).size();
    }

    private boolean didAnyOpponentGainLifeThisTurn(GameData gameData, UUID controllerId, int minimumAmount) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            int gained = gameData.getLifeGainedThisTurn(playerId);
            if (gained >= Math.max(1, minimumAmount)) {
                return true;
            }
        }
        return false;
    }

    private boolean didAnyPlayerLoseLifeThisTurn(GameData gameData, int minimumAmount) {
        int threshold = Math.max(1, minimumAmount);
        return gameData.orderedPlayerIds.stream()
                .anyMatch(playerId -> LifeHistory.lifeLost(gameData.turnHistory(), playerId) >= threshold);
    }

    private boolean didAnyPlayerReceiveCombatDamageAtLeast(GameData gameData, int minimumAmount) {
        int threshold = Math.max(1, minimumAmount);
        return gameData.orderedPlayerIds.stream()
                .anyMatch(playerId -> DamageHistory.sum(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.toPlayer(playerId))) >= threshold);
    }

    private boolean didAnyPlayerReceiveCombatDamageBySubtype(GameData gameData, CardSubtype subtype) {
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.combat().and(DamageHistory.toAnyPlayer())
                .and(DamageHistory.bySubtype(subtype)));
    }

    private int activationCountThisTurn(GameData gameData, ConditionContext ctx, int abilityIndex) {
        if (ctx.sourcePermanentId() == null) return 0;
        var perAbilityCounts = gameData.activatedAbilityUsesThisTurn.get(ctx.sourcePermanentId());
        if (perAbilityCounts == null) return 0;
        return perAbilityCounts.getOrDefault(abilityIndex, 0);
    }

    /**
     * "if this permanent entered the battlefield this turn" — the source's card is looked up in the
     * entered-this-turn record. The source may already have left the battlefield when the condition
     * is re-checked at resolution, so the card, not a live permanent, is what is matched.
     */
    private boolean sourceEnteredThisTurn(GameData gameData, ConditionContext ctx) {
        Permanent source = sourcePermanent(gameData, ctx);
        Card sourceCard = source != null ? source.getCard() : ctx.sourceCard();
        if (sourceCard == null) return false;
        return EntryHistory.entered(gameData.turnHistory(), sourceCard.getId());
    }

    private long countPermanentsEnteredThisTurn(GameData gameData, ConditionContext ctx, PermanentEnteredThisTurn c) {
        UUID playerId = c.scope() == CountScope.TARGET_PLAYER ? thatPlayer(gameData, ctx) : ctx.controllerId();
        Stream<Card> entered = c.scope() == CountScope.ANY_PLAYER
                ? EntryHistory.cardsEntered(gameData.turnHistory())
                : EntryHistory.cardsEnteredUnder(gameData.turnHistory(), playerId).stream();
        return entered
                .filter(card -> predicateEvaluationService.matchesCardPredicate(card, c.predicate(), null, gameData))
                .count();
    }

    private boolean anotherPermanentEnteredThisTurn(
            GameData gameData, ConditionContext ctx, AnotherPermanentEnteredThisTurn condition) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        UUID sourceCardId = ctx.sourceCard().getId();
        return EntryHistory.cardsEnteredUnder(gameData.turnHistory(), ctx.controllerId())
                .stream()
                .filter(card -> !card.getId().equals(sourceCardId))
                .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                        card, condition.predicate(), null, gameData));
    }

    private boolean anotherPermanentEnteredLastTurn(
            GameData gameData, ConditionContext ctx, AnotherPermanentEnteredLastTurn condition) {
        if (ctx.controllerId() == null || ctx.sourceCard() == null) return false;
        UUID sourceCardId = ctx.sourceCard().getId();
        return gameData.permanentsEnteredBattlefieldLastTurn
                .getOrDefault(ctx.controllerId(), List.of())
                .stream()
                .filter(card -> !card.getId().equals(sourceCardId))
                .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                        card, condition.predicate(), null, gameData));
    }

    private boolean sourceEnteredBattlefieldThisTurn(GameData gameData, ConditionContext ctx, Permanent source) {
        if (gameQueryService.findPermanentById(gameData, source.getId()) == null) {
            // The source left the battlefield: its last known information says when that object entered,
            // not when a later object of the same card did.
            return source.getEnteredBattlefieldTurnNumber() == gameData.turnNumber;
        }
        UUID cardId = source.getCard().getId();
        return ctx.controllerId() == null
                ? EntryHistory.entered(gameData.turnHistory(), cardId)
                : EntryHistory.enteredUnder(gameData.turnHistory(), cardId, ctx.controllerId());
    }

    private boolean sourceHasSubtype(GameData gameData, ConditionContext ctx, CardSubtype subtype) {
        Permanent source = sourcePermanent(gameData, ctx);
        if (source != null) {
            return gameQueryService.hasEffectiveSubtype(gameData, source, subtype);
        }
        return ctx.sourceCard() != null && ctx.sourceCard().getSubtypes().contains(subtype);
    }

    private boolean sourceWasCrewedBySubtypeThisTurn(GameData gameData, ConditionContext ctx,
                                                     CardSubtype subtype) {
        UUID sourceId = ctx.sourcePermanentId() != null
                ? ctx.sourcePermanentId()
                : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId();
        return CrewHistory.crewedBySubtype(gameData.turnHistory(), sourceId, subtype);
    }

    private int countCardsInLibrary(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        List<Card> deck = gameData.playerDecks.get(controllerId);
        return deck == null ? 0 : deck.size();
    }

    private int countMatchingCardsInLibrary(GameData gameData, UUID controllerId, CardPredicate filter) {
        if (controllerId == null) return 0;
        return countMatchingCards(gameData.playerDecks.get(controllerId), gameData, controllerId, filter);
    }

    private int startingDeckSize(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        Integer startingDeckSize = gameData.startingDeckSizes.get(controllerId);
        if (startingDeckSize != null) return startingDeckSize;
        return countCardsInLibrary(gameData, controllerId);
    }

    private boolean anyGraveyardAtLeast(GameData gameData, int threshold) {
        return gameData.playerGraveyards.values().stream().anyMatch(graveyard -> graveyard.size() >= threshold);
    }

    private int totalCreatureCardsInGraveyards(GameData gameData) {
        return gameData.playerGraveyards.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .filter(card -> !card.isToken() && card.hasType(CardType.CREATURE))
                .mapToInt(card -> 1)
                .sum();
    }

    private boolean anyOpponentGraveyardAtLeast(GameData gameData, UUID controllerId, int threshold) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard != null && graveyard.size() >= threshold) {
                return true;
            }
        }
        return false;
    }

    private boolean didAnyOpponentLoseLifeLastTurn(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            if (gameData.lifeLostLastTurn.getOrDefault(playerId, 0) > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean wasAnyOpponentDealtNoncombatDamage(Map<UUID, Integer> noncombatDamageByPlayer,
                                                        GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;
            if (noncombatDamageByPlayer.getOrDefault(playerId, 0) > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean opponentOwnsCardInExile(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        return gameData.exiledCards.stream()
                .anyMatch(entry -> !controllerId.equals(entry.ownerId()));
    }

    private boolean controllerOwnsCardInExile(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        return gameData.exiledCards.stream()
                .anyMatch(entry -> controllerId.equals(entry.ownerId()));
    }

    private boolean anyLibraryAtMost(GameData gameData, int threshold) {
        return gameData.playerDecks.values().stream().anyMatch(deck -> deck.size() <= threshold);
    }

    private boolean anyPlayerHandAtMost(GameData gameData, int threshold) {
        return gameData.orderedPlayerIds.stream()
                .anyMatch(playerId -> countCardsInHand(gameData, playerId) <= threshold);
    }

    private int countCardsInHand(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        List<Card> hand = gameData.playerHands.get(controllerId);
        return hand == null ? 0 : hand.size();
    }

    private int countMatchingCardsInHand(GameData gameData, UUID controllerId,
                                         com.github.laxika.magicalvibes.model.filter.CardPredicate filter) {
        if (controllerId == null) return 0;
        List<Card> hand = gameData.playerHands.get(controllerId);
        if (hand == null) return 0;
        return (int) hand.stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, controllerId))
                .count();
    }

    private int countMatchingCardsInHandGraveyardAndLibrary(GameData gameData, UUID controllerId,
                                                            CardPredicate filter) {
        if (controllerId == null) return 0;
        return countMatchingCards(gameData.playerHands.get(controllerId), gameData, controllerId, filter)
                + countMatchingCards(gameData.playerGraveyards.get(controllerId), gameData, controllerId, filter)
                + countMatchingCards(gameData.playerDecks.get(controllerId), gameData, controllerId, filter);
    }

    private int countMatchingCards(List<Card> cards, GameData gameData, UUID controllerId,
                                   CardPredicate filter) {
        if (cards == null) return 0;
        return (int) cards.stream()
                .filter(card -> !card.isToken())
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, controllerId))
                .count();
    }

    private boolean cardsStillInZone(GameData gameData, ConditionContext ctx, CardsStillInZone condition) {
        return condition.entryVersions().entrySet().stream().anyMatch(card -> switch (condition.zone()) {
            case HAND -> gameData.playerHands.getOrDefault(ctx.controllerId(), List.of()).stream()
                    .anyMatch(inHand -> inHand.getId().equals(card.getKey()))
                    && gameData.handEntryVersions.getOrDefault(card.getKey(), 0L).equals(card.getValue());
            case EXILE -> gameData.isInExileStay(card.getKey(), card.getValue());
            default -> throw new IllegalArgumentException("No cards-still-in-zone condition reads " + condition.zone());
        });
    }

    private int countMatchingCardsInExile(GameData gameData, UUID ownerId, CardPredicate filter) {
        if (ownerId == null) return 0;
        int count = 0;
        for (var entry : gameData.exiledCards) {
            if (!ownerId.equals(entry.ownerId()) || entry.card().isToken()) continue;
            if (entry.faceDown() && filter instanceof CardHasAdventurePredicate) continue;
            boolean matches = GameQueryService.isStaticEvaluationActive()
                    ? predicateEvaluationService.matchesCardPredicate(entry.card(), filter, null, gameData)
                    : filter == null || predicateEvaluationService.matchesCardPredicate(
                            entry.card(), filter, null, gameData, ownerId);
            if (matches) count++;
        }
        return count;
    }

    private boolean sourceExiledCardsMatchingAtLeast(GameData gameData, ConditionContext ctx,
                                                     int threshold, CardPredicate filter) {
        if (ctx.sourcePermanentId() == null) return false;
        long count = gameData.exiledCards.stream()
                .filter(entry -> entry.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()))
                .filter(entry -> !entry.card().isToken())
                .filter(entry -> GameQueryService.isStaticEvaluationActive()
                        ? predicateEvaluationService.matchesCardPredicate(entry.card(), filter, null, gameData)
                        : predicateEvaluationService.matchesCardPredicate(
                                entry.card(), filter, null, gameData, entry.ownerId()))
                .count();
        return count >= threshold;
    }

    private boolean isTopCardOfLibraryColor(GameData gameData, UUID controllerId, TopCardOfLibraryColor c) {
        if (controllerId == null) return false;
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) return false;
        return gameData.colorsOf(deck.getFirst()).contains(c.color());
    }

    private boolean isTopCardOfLibraryType(GameData gameData, UUID controllerId, TopCardOfLibraryType c) {
        if (controllerId == null) return false;
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) return false;
        return deck.getFirst().hasType(c.cardType());
    }

    /**
     * The top card of {@code libraryOwnerId}'s library matches the condition's predicate, a source-relative one ("if it
     * shares a creature type with this creature", kinship) judged against the source, or its last known information
     * once it has left the battlefield (CR 608.2h).
     */
    private boolean isTopCardOfLibraryMatchesPredicate(
            GameData gameData, ConditionContext ctx, UUID libraryOwnerId, TopCardOfLibraryMatchesPredicate c) {
        if (libraryOwnerId == null) return false;
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        if (deck == null || deck.isEmpty()) return false;
        return predicateEvaluationService.matchesCardPredicate(deck.getFirst(), c.predicate(),
                ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, libraryOwnerId,
                ctx.sourcePermanentId(), null, ctx.xValue(), sourcePermanent(gameData, ctx));
    }

    /**
     * The players a condition's {@code subject} names: "you" is the condition's controller wherever it is checked; any
     * other subject is resolved through the stack entry the condition is judged for, as that entry's effects resolve
     * it, or, with no entry, for the condition's source permanent when the subject reads no stack entry. None when
     * neither can name them.
     */
    private List<UUID> conditionPlayers(GameData gameData, ConditionContext ctx, PlayerSubject subject) {
        if (subject instanceof PlayerSubject.You) {
            return ctx.controllerId() == null ? List.of() : List.of(ctx.controllerId());
        }
        if (ctx.resolvingEntry() != null) {
            return subjectResolutionService.players(gameData, ctx.resolvingEntry(), null, subject);
        }
        Permanent source = sourcePermanent(gameData, ctx);
        return source != null && !subject.needsStackEntry()
                ? subjectResolutionService.players(gameData, source, subject)
                : List.of();
    }

    /** The first player {@link #conditionPlayers} names, or {@code null}. */
    private UUID firstConditionPlayer(GameData gameData, ConditionContext ctx, PlayerSubject subject) {
        List<UUID> players = conditionPlayers(gameData, ctx, subject);
        return players.isEmpty() ? null : players.getFirst();
    }

    /**
     * The permanents a condition's {@code subject} names, each as it is on the battlefield or, once it has left, as it
     * last existed there (CR 608.2h): resolved through the stack entry the condition is judged for, as that entry's
     * effects resolve it, or, with no entry, for the condition's source permanent when the subject reads no stack entry.
     */
    private List<Permanent> conditionPermanents(GameData gameData, ConditionContext ctx, PermanentSubject subject) {
        if (ctx.resolvingEntry() == null) {
            Permanent source = sourcePermanent(gameData, ctx);
            return source != null && !subject.needsStackEntry()
                    ? subjectResolutionService.permanents(gameData, source, subject)
                    : List.of();
        }
        List<Permanent> permanents = new ArrayList<>();
        for (UUID id : subjectResolutionService.permanentIds(gameData, ctx.resolvingEntry(), null, subject)) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                permanent = lastKnownPermanent(gameData, id);
            }
            if (permanent != null) {
                permanents.add(permanent);
            }
        }
        return permanents;
    }

    /**
     * Soulbond self-ETB intervening-if: source is unpaired and controller controls another unpaired creature.
     */
    private boolean canSoulbond(GameData gameData, ConditionContext ctx) {
        Permanent source = sourcePermanent(gameData, ctx);
        if (source == null || source.getPairedWithId() != null) {
            return false;
        }
        if (!isCreatureForCondition(gameData, source)) {
            return false;
        }
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return false;
        }
        for (Permanent p : battlefield) {
            if (p.getId().equals(source.getId())) {
                continue;
            }
            if (p.getPairedWithId() == null && isCreatureForCondition(gameData, p)) {
                return true;
            }
        }
        return false;
    }

    private int countBlockersOfSource(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null) return 0;
        final int[] blockerCount = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isBlocking() && permanent.getBlockingTargetIds().contains(ctx.sourcePermanentId())) {
                blockerCount[0]++;
            }
        });
        return blockerCount[0];
    }

    private boolean sourceBlocksWithAtLeastAndOnlyMatchingBlockers(
            GameData gameData, ConditionContext ctx,
            SourceBlocksWithAtLeastAndOnlyMatchingBlockers condition) {
        Permanent source = sourcePermanent(gameData, ctx);
        UUID attackerId = ctx.triggeringPermanentId();
        if (source == null || attackerId == null || !source.isBlocking()
                || !source.getBlockingTargetIds().contains(attackerId)) {
            return false;
        }

        final int[] blockerCount = {0};
        final boolean[] allBlockersMatch = {true};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (!permanent.isBlocking() || !permanent.getBlockingTargetIds().contains(attackerId)) {
                return;
            }
            blockerCount[0]++;
            if (!matchesPermanent(gameData, permanent, condition.blockerPredicate(), ctx)) {
                allBlockersMatch[0] = false;
            }
        });
        return blockerCount[0] >= condition.minimumBlockers() && allBlockersMatch[0];
    }

    private boolean imprintedCardMatches(GameData gameData, ConditionContext ctx, ImprintedCardMatches condition) {
        Permanent source = sourcePermanent(gameData, ctx);
        Card sourceCard = source != null ? source.getCard() : ctx.sourceCard();
        if (sourceCard == null) return false;
        Card imprintedCard = ctx.triggeringCard() != null
                ? ctx.triggeringCard() : gameData.getImprintedCard(sourceCard);
        boolean discardedCard = "discarded card".equals(condition.subject());
        // An ability that resolves with a snapshot of the card its cost exiled uses that card's last
        // known information if it has since left exile (CR 608.2h); a static check needs it still exiled.
        boolean lastKnownCostCard = !ctx.staticEvaluation() && ctx.triggeringCard() != null;
        return imprintedCard != null
                && (discardedCard || lastKnownCostCard || gameData.findExiledCard(imprintedCard.getId()) != null)
                && predicateEvaluationService.matchesCardPredicate(
                imprintedCard, condition.filter(), sourceCard.getId(), gameData, ctx.controllerId());
    }

    private int countExiledCardTypesWithSource(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanentId() == null) {
            return 0;
        }
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        gameData.exiledCards.stream()
                .filter(entry -> entry.exiledWith(ctx.sourcePermanentId(), ctx.sourceCard()))
                .map(entry -> entry.card())
                .forEach(card -> {
                    if (card.getType() != null) {
                        found.add(card.getType());
                    }
                    found.addAll(card.getAdditionalTypes());
                });
        return found.size();
    }

    /**
     * "That player" of a trigger event about a permanent: the context's target when it is a player, else the
     * controller of the context's triggering permanent (as the trigger pipeline judges a "whenever a land an opponent
     * controls enters" ability's intervening "if": Archaeomancer's Map, Tunnel Ignus).
     */
    /** The context's target player, or the controller of the targeted permanent; {@code null} when there is none. */
    private UUID judgedPlayer(GameData gameData, ConditionContext ctx) {
        if (ctx.targetId() == null) {
            return null;
        }
        if (gameData.playerIds.contains(ctx.targetId())) {
            return ctx.targetId();
        }
        return gameQueryService.findPermanentController(gameData, ctx.targetId());
    }

    private UUID thatPlayer(GameData gameData, ConditionContext ctx) {
        if (ctx.targetId() != null && gameData.playerIds.contains(ctx.targetId())) {
            return ctx.targetId();
        }
        return ctx.triggeringPermanentId() == null ? null
                : gameQueryService.findPermanentController(gameData, ctx.triggeringPermanentId());
    }

    private boolean imprintedCardNameMatches(GameData gameData, ConditionContext ctx) {
        // The entering permanent: the context's triggering card, else its triggering permanent's (as the trigger
        // pipeline judges an enter trigger's options).
        Permanent triggering = ctx.triggeringPermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
        List<String> enteringNames = triggering != null ? gameQueryService.namesOf(gameData, triggering)
                : CardNames.of(ctx.triggeringCard());
        Permanent source = sourcePermanent(gameData, ctx);
        if (source == null) return false;
        Card imprintedCard = gameData.getImprintedCard(source.getCard());
        // The imprint refers to "the exiled card": once it has left exile there is none to match.
        return imprintedCard != null && gameData.findExiledCard(imprintedCard.getId()) != null
                && CardNames.share(CardNames.of(imprintedCard), enteringNames);
    }

    private boolean isFreerunningMet(GameData gameData, UUID controllerId) {
        if (controllerId == null) {
            return false;
        }
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.combat().and(DamageHistory.toAnyPlayer())
                .and(DamageHistory.byController(controllerId))
                .and(DamageHistory.bySubtype(CardSubtype.ASSASSIN)
                        .or(damage -> damage.source().commander())));
    }
}
