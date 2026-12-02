package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.champions.data.Ability
import com.tambapps.pokemon.champions.data.Move
import com.tambapps.pokemon.champions.engine.description.CalcFactsBuilder
import kotlin.math.min

/** Ported from basePowerFunc, scoped to the moves that exist in Champions and have a formula-driven power. */
internal object BasePowerResolver {

  fun resolve(
    move: Move,
    moveUse: MoveUse,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    field: Battlefield,
    facts: CalcFactsBuilder = CalcFactsBuilder(),
    defenderAbility: Ability = defender.resolvedAbility,
  ): Int {
    val custom = customBasePower(move, moveUse, attacker, defender, field, defenderAbility)
    val base = custom ?: move.basePower
    describeBasePower(move, base, moveUse, attacker, field, facts, defenderAbility)
    return if (move.hasEscalatingPower) base * moveUse.hitNumber else base
  }

  // the source's basePowerFunc facts, for the custom powers ported above
  private fun describeBasePower(
    move: Move,
    power: Int,
    moveUse: MoveUse,
    attacker: BattlePokemon,
    field: Battlefield,
    facts: CalcFactsBuilder,
    defenderAbility: Ability,
  ) {
    val isChanged = power != move.basePower
    when (move.name.value) {
      "Gyro Ball", "Electro Ball", "Eruption", "Water Spout", "Dragon Energy", "Flail", "Reversal",
      "Hard Press", "Crush Grip", "Wring Out", "Stored Power", "Power Trip" -> facts.moveBP = power.toDouble()
      "Low Kick", "Grass Knot" -> {
        facts.moveBP = power.toDouble()
        if (defenderAbility in WEIGHT_ABILITIES) facts.defenderAbility(defenderAbility)
      }
      "Heavy Slam", "Heat Crash" -> {
        facts.moveBP = power.toDouble()
        if (defenderAbility in WEIGHT_ABILITIES) facts.defenderAbility(defenderAbility)
        if (attacker.resolvedAbility in WEIGHT_ABILITIES) facts.attackerAbility(attacker.resolvedAbility)
      }
      FLING -> {
        facts.moveBP = power.toDouble()
        facts.attackerItem(attacker.effectiveItem)
      }
      "Acrobatics", "Hex", "Infernal Parade", "Rising Voltage" -> if (isChanged) facts.moveBP = power.toDouble()
      "Weather Ball" -> if (isChanged) {
        facts.moveBP = power.toDouble()
        if (field.weather != Weather.NONE) facts.weather(field.weather) else facts.attackerAbility(attacker.resolvedAbility)
        facts.moveType(effectiveTypeOf(move, attacker, field))
      }
      "Terrain Pulse" -> if (isChanged) {
        facts.moveBP = power.toDouble()
        facts.terrain(field.terrain)
        facts.moveType(effectiveTypeOf(move, attacker, field))
      }
      "Last Respects", "Rage Fist" -> if (moveUse.priorPowerBoosts > 0) facts.moveBP = power.toDouble()
      else -> if (isDoubledByUse(move, moveUse)) facts.moveBP = power.toDouble()
    }
  }

  private val WEIGHT_ABILITIES = setOf(Ability.HEAVY_METAL, Ability.LIGHT_METAL)

  // Payback-style moves doubled by the move use, except Lash Out, doubled among BasePowerMods instead
  private fun isDoubledByUse(move: Move, moveUse: MoveUse) = moveUse.isPowerDoubled && move.name.value != LASH_OUT

  private fun customBasePower(
    move: Move,
    moveUse: MoveUse,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    field: Battlefield,
    defenderAbility: Ability,
  ): Int? =
    when (move.name.value) {
      "Gyro Ball" -> gyroBallPower(attacker, defender, field)
      "Electro Ball" -> electroBallPower(attacker, defender, field)
      FLING -> Fling.power(attacker)
      "Low Kick", "Grass Knot" -> weightTierPower(defender.species.weightKg)
      "Heavy Slam", "Heat Crash" -> weightRatioPower(attacker.species.weightKg / defender.species.weightKg)
      "Eruption", "Water Spout", "Dragon Energy" -> maxOf(1, 150 * attacker.hp / attacker.maxHp)
      "Flail", "Reversal" -> hpFractionPower(attacker.hp, attacker.maxHp)
      "Hard Press" -> targetHpPower(100, defender.hp, defender.maxHp)
      "Crush Grip", "Wring Out" -> targetHpPower(120, defender.hp, defender.maxHp)
      "Stored Power", "Power Trip" -> 20 + 20 * countPositiveBoosts(attacker.boosts)
      "Acrobatics" -> if (attacker.holdsItem) 55 else 110
      // Comatose counting as a status
      "Hex", "Infernal Parade" -> move.basePower * (if (defender.status.isNonHealthy || defenderAbility == Ability.COMATOSE) 2 else 1)
      "Weather Ball" -> move.basePower * (if (field.weather != Weather.NONE || attacker.resolvedAbility == Ability.MEGA_SOL) 2 else 1)
      "Terrain Pulse" -> move.basePower * (if (field.terrain != Terrain.NONE && attacker.isAttackerGrounded(field)) 2 else 1)
      "Rising Voltage" -> move.basePower * (if (field.terrain == Terrain.ELECTRIC && defender.isDefenderGrounded(field)) 2 else 1)
      "Last Respects", "Rage Fist" -> move.basePower * (moveUse.priorPowerBoosts + 1)
      else -> if (isDoubledByUse(move, moveUse)) move.basePower * 2 else null
    }

  // both use the final speeds: Choice Scarf, Tailwind, paralysis...
  private fun gyroBallPower(attacker: BattlePokemon, defender: BattlePokemon, field: Battlefield): Int {
    val attackerSpeed = SpeedCalculator.effectiveSpeed(attacker, field, isAttackerSide = true)
    val defenderSpeed = SpeedCalculator.effectiveSpeed(defender, field, isAttackerSide = false)
    return min(150, 25 * defenderSpeed / attackerSpeed + 1)
  }

  private fun electroBallPower(attacker: BattlePokemon, defender: BattlePokemon, field: Battlefield): Int {
    val attackerSpeed = SpeedCalculator.effectiveSpeed(attacker, field, isAttackerSide = true)
    val defenderSpeed = SpeedCalculator.effectiveSpeed(defender, field, isAttackerSide = false)
    val ratio = if (defenderSpeed == 0) 0 else attackerSpeed / defenderSpeed
    return when {
      ratio >= 4 -> 150
      ratio >= 3 -> 120
      ratio >= 2 -> 80
      ratio >= 1 -> 60
      else -> 40
    }
  }

  private fun weightTierPower(weightKg: Double): Int = when {
    weightKg >= 200 -> 120
    weightKg >= 100 -> 100
    weightKg >= 50 -> 80
    weightKg >= 25 -> 60
    weightKg >= 10 -> 40
    else -> 20
  }

  private fun weightRatioPower(ratio: Double): Int = when {
    ratio >= 5 -> 120
    ratio >= 4 -> 100
    ratio >= 3 -> 80
    ratio >= 2 -> 60
    else -> 40
  }

  private fun hpFractionPower(currentHp: Int, maxHp: Int): Int {
    val p = 48 * currentHp / maxHp
    return when {
      p <= 1 -> 200
      p <= 4 -> 150
      p <= 9 -> 100
      p <= 16 -> 80
      p <= 32 -> 40
      else -> 20
    }
  }

  // the target's remaining HP fraction of the move's maximum power: 100 for Hard Press, 120 for Crush Grip and Wring Out
  private fun targetHpPower(maxPower: Int, defenderHp: Int, defenderMaxHp: Int): Int {
    val hpPer4096 = defenderHp * 0x1000 / defenderMaxHp
    return pokeRound(maxPower * 100 * hpPer4096, 0x1000) / 100
  }

  private fun countPositiveBoosts(boosts: StatBoosts): Int =
    listOf(boosts.attack, boosts.defense, boosts.specialAttack, boosts.specialDefense, boosts.speed)
      .filter { it > 0 }
      .sum()
}
