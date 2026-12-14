import { Injectable } from '@angular/core';
import {
  WebsocketService, MessageType, PlayCardMessage,
  CombatDamageTargetView, CombatDamageAssignmentNotification
} from './websocket.service';

@Injectable({ providedIn: 'root' })
export class DamageChoiceService {

  constructor(private websocketService: WebsocketService) {}

  // --- Damage distribution state ---
  distributingDamage = false;
  damageDistributionCardIndex = -1;
  damageDistributionCardName = '';
  damageDistributionXValue = 0;
  damageAssignments: Map<string, number> = new Map();

  // --- Combat damage assignment state ---
  assigningCombatDamage = false;
  combatDamageAttackerName = '';
  combatDamageTotalDamage = 0;
  combatDamageTargets: CombatDamageTargetView[] = [];
  combatDamageAssignments: Map<string, number> = new Map();
  combatDamageIsTrample = false;
  combatDamageIsDeathtouch = false;
  combatDamageAttackerIndex = -1;

  reset(): void {
    this.distributingDamage = false;
    this.damageDistributionCardIndex = -1;
    this.damageDistributionCardName = '';
    this.damageDistributionXValue = 0;
    this.damageAssignments = new Map();
    this.assigningCombatDamage = false;
    this.combatDamageAttackerName = '';
    this.combatDamageTotalDamage = 0;
    this.combatDamageTargets = [];
    this.combatDamageAssignments = new Map();
    this.combatDamageIsTrample = false;
    this.combatDamageIsDeathtouch = false;
    this.combatDamageAttackerIndex = -1;
  }

  // ========== Message handlers ==========

  handleCombatDamageAssignment(msg: CombatDamageAssignmentNotification): void {
    this.assigningCombatDamage = true;
    this.combatDamageAttackerName = msg.attackerName;
    this.combatDamageTotalDamage = msg.totalDamage;
    this.combatDamageTargets = msg.validTargets;
    this.combatDamageAssignments = new Map();
    this.combatDamageIsTrample = msg.isTrample;
    this.combatDamageIsDeathtouch = msg.isDeathtouch;
    this.combatDamageAttackerIndex = msg.attackerIndex;
  }

  // ========== Spell damage distribution ==========

  get damageDistributionRemaining(): number {
    let assigned = 0;
    this.damageAssignments.forEach(v => assigned += v);
    return this.damageDistributionXValue - assigned;
  }

  assignDamage(permanentId: string): void {
    if (!this.distributingDamage || this.damageDistributionRemaining <= 0) return;
    const current = this.damageAssignments.get(permanentId) ?? 0;
    this.damageAssignments.set(permanentId, current + 1);
  }

  unassignDamage(permanentId: string): void {
    if (!this.distributingDamage) return;
    const current = this.damageAssignments.get(permanentId) ?? 0;
    if (current <= 1) {
      this.damageAssignments.delete(permanentId);
    } else {
      this.damageAssignments.set(permanentId, current - 1);
    }
  }

  getDamageAssigned(permanentId: string): number {
    return this.damageAssignments.get(permanentId) ?? 0;
  }

  confirmDamageDistribution(): void {
    if (this.damageDistributionRemaining !== 0) return;
    const assignments: Record<string, number> = {};
    this.damageAssignments.forEach((v, k) => assignments[k] = v);
    const message: PlayCardMessage = {
      type: MessageType.PLAY_CARD,
      cardIndex: this.damageDistributionCardIndex,
      xValue: this.damageDistributionXValue,
      damageAssignments: assignments
    };
    this.websocketService.send(message);
    this.cancelDamageDistribution();
  }

  cancelDamageDistribution(): void {
    this.distributingDamage = false;
    this.damageDistributionCardIndex = -1;
    this.damageDistributionCardName = '';
    this.damageDistributionXValue = 0;
    this.damageAssignments = new Map();
  }

  // ========== Combat damage assignment ==========

  get combatDamageRemaining(): number {
    let assigned = 0;
    this.combatDamageAssignments.forEach(v => assigned += v);
    return this.combatDamageTotalDamage - assigned;
  }

  get combatDamageAssignedToOverflow(): number {
    let assigned = 0;
    for (const target of this.combatDamageTargets) {
      if (target.isPlayer) assigned += this.combatDamageAssignments.get(target.id) ?? 0;
    }
    return assigned;
  }

  get isCombatDamageAssignmentValid(): boolean {
    if (this.combatDamageRemaining !== 0) return false;
    if (!this.combatDamageIsTrample) return true;
    // Trample (CR 510.1c): lethal damage to each blocker is required only when damage is
    // assigned to the player or planeswalker the creature is attacking.
    if (this.combatDamageAssignedToOverflow === 0) return true;
    for (const target of this.combatDamageTargets) {
      if (this.isTargetMissingLethalDamage(target)) return false;
    }
    return true;
  }

  getLethalRequiredForTarget(target: CombatDamageTargetView): number {
    if (target.isPlayer) return 0;
    return this.combatDamageIsDeathtouch
      ? Math.max(0, 1 - target.currentDamage)
      : target.lethalDamageThreshold - target.currentDamage;
  }

  isTargetMissingLethalDamage(target: CombatDamageTargetView): boolean {
    if (!this.combatDamageIsTrample || target.isPlayer) return false;
    if (this.combatDamageAssignedToOverflow === 0) return false;
    const lethal = this.getLethalRequiredForTarget(target);
    const assigned = this.combatDamageAssignments.get(target.id) ?? 0;
    return assigned < lethal;
  }

  assignCombatDamage(targetId: string): void {
    if (!this.assigningCombatDamage || this.combatDamageRemaining <= 0) return;
    const current = this.combatDamageAssignments.get(targetId) ?? 0;
    this.combatDamageAssignments.set(targetId, current + 1);
  }

  unassignCombatDamage(targetId: string): void {
    if (!this.assigningCombatDamage) return;
    const current = this.combatDamageAssignments.get(targetId) ?? 0;
    if (current <= 1) {
      this.combatDamageAssignments.delete(targetId);
    } else {
      this.combatDamageAssignments.set(targetId, current - 1);
    }
  }

  getCombatDamageAssigned(targetId: string): number {
    return this.combatDamageAssignments.get(targetId) ?? 0;
  }

  confirmCombatDamageAssignment(): void {
    if (!this.isCombatDamageAssignmentValid) return;
    const assignments: Record<string, number> = {};
    this.combatDamageAssignments.forEach((v, k) => assignments[k] = v);
    this.websocketService.send({
      type: MessageType.COMBAT_DAMAGE_ASSIGNED,
      attackerIndex: this.combatDamageAttackerIndex,
      damageAssignments: assignments
    });
    this.cancelCombatDamageAssignment();
  }

  cancelCombatDamageAssignment(): void {
    this.assigningCombatDamage = false;
    this.combatDamageAttackerName = '';
    this.combatDamageTotalDamage = 0;
    this.combatDamageTargets = [];
    this.combatDamageAssignments = new Map();
    this.combatDamageIsTrample = false;
    this.combatDamageIsDeathtouch = false;
    this.combatDamageAttackerIndex = -1;
  }
}
