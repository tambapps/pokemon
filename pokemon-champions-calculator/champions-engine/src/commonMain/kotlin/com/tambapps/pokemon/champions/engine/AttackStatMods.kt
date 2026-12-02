package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.PokeType
import com.tambapps.pokemon.champions.data.Ability
import com.tambapps.pokemon.champions.data.Item
import com.tambapps.pokemon.champions.data.Move
import com.tambapps.pokemon.champions.data.MoveCategory
import com.tambapps.pokemon.champions.engine.description.CalcFactsBuilder

/** Ported from calcAtMods, scoped to Champions. */
internal object AttackStatMods {

  fun resolve(
    move: Move,
    effectiveType: PokeType,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    field: Battlefield,
    facts: CalcFactsBuilder = CalcFactsBuilder(),
    defenderAbility: Ability = defender.resolvedAbility,
  ): List<Int> {
    val category = effectiveCategoryOf(move, attacker, defender)
    val mods = mutableListOf<Int>()

    // Slow Start, Defeatist
    if ((attacker.resolvedAbility == Ability.SLOW_START && attacker.abilityIsActive && category == MoveCategory.PHYSICAL) ||
      (attacker.resolvedAbility == Ability.DEFEATIST && attacker.hp <= attacker.maxHp / 2.0)
    ) {
      mods.add(0x800)
      facts.attackerAbility(attacker.resolvedAbility)
    }
    if (attacker.resolvedAbility == Ability.FLOWER_GIFT && attacker.species.name.value == "Cherrim" && field.weather == Weather.SUN &&
      category == MoveCategory.PHYSICAL
    ) {
      mods.add(0x1800)
      facts.attackerAbility(attacker.resolvedAbility)
      facts.weather(field.weather)
    }
    // Champions' Flash Fire boost, kept after the ability is gone
    if (field.attackerSide.hasFlashFireBoost && effectiveType == PokeType.FIRE &&
      !(attacker.resolvedAbility == Ability.FLASH_FIRE && attacker.abilityIsActive)
    ) {
      mods.add(0x1800)
      facts.hasFlashFireBoost = true
    }

    val oneAndHalfMod = offensiveOneAndHalfMod(move, effectiveType, attacker, category)
    val solarPower = solarPowerMod(attacker, category, field)
    when {
      oneAndHalfMod != null -> {
        mods.add(oneAndHalfMod)
        facts.attackerAbility(attacker.resolvedAbility)
      }
      solarPower != null -> {
        mods.add(solarPower)
        facts.attackerAbility(attacker.resolvedAbility)
        facts.weather(field.weather)
      }
      // Protosynthesis, Quark Drive, Transistor
      (attacker.paradoxBoostedStat(field) == BoostableStat.ATTACK && category == MoveCategory.PHYSICAL) ||
        (attacker.paradoxBoostedStat(field) == BoostableStat.SPECIAL_ATTACK && category == MoveCategory.SPECIAL) ||
        (attacker.resolvedAbility == Ability.TRANSISTOR && effectiveType == PokeType.ELECTRIC) -> {
        mods.add(0x14CD)
        facts.attackerAbility(attacker.resolvedAbility)
      }
      (attacker.resolvedAbility == Ability.ORICHALCUM_PULSE && field.weather == Weather.SUN && category == MoveCategory.PHYSICAL) ||
        (attacker.resolvedAbility == Ability.HADRON_ENGINE && field.terrain == Terrain.ELECTRIC && category == MoveCategory.SPECIAL) -> {
        mods.add(0x1555)
        facts.attackerAbility(attacker.resolvedAbility)
      }
    }

    defensiveHalfMod(effectiveType, defenderAbility)?.let {
      mods.add(it)
      facts.defenderAbility(defenderAbility)
    }
    offensiveDoubleMod(effectiveType, attacker, category)?.let {
      mods.add(it)
      facts.attackerAbility(attacker.resolvedAbility)
    }
    itemMod(attacker, category)?.let {
      mods.add(it)
      facts.attackerItem(attacker.effectiveItem)
    }

    return mods
  }

  /** The 2x items, else the 1.5x ones (Soul Dew's is only before Gen 7: a 1.2x base power boost since, see BasePowerMods) */
  private fun itemMod(attacker: BattlePokemon, category: MoveCategory): Int? {
    val item = attacker.effectiveItem
    val species = attacker.species.name.value
    val doubles = (item == Item.THICK_CLUB && species in THICK_CLUB_USERS && category == MoveCategory.PHYSICAL) ||
      (item == Item.DEEP_SEA_TOOTH && species == "Clamperl" && category == MoveCategory.SPECIAL) ||
      (item == Item.LIGHT_BALL && "Pikachu" in species)
    if (doubles) return 0x2000
    val oneAndHalf = (item == Item.CHOICE_BAND && category == MoveCategory.PHYSICAL) ||
      (item == Item.CHOICE_SPECS && category == MoveCategory.SPECIAL)
    return if (oneAndHalf) 0x1800 else null
  }

  private val THICK_CLUB_USERS = setOf("Cubone", "Marowak", "Marowak-Alola")

  private fun offensiveOneAndHalfMod(move: Move, effectiveType: PokeType, attacker: BattlePokemon, category: MoveCategory): Int? {
    val belowThirdHp = attacker.hp <= attacker.maxHp / 3
    val qualifies = (attacker.resolvedAbility == Ability.GUTS && attacker.status.isNonHealthy && category == MoveCategory.PHYSICAL) ||
      (attacker.resolvedAbility == Ability.OVERGROW && belowThirdHp && effectiveType == PokeType.GRASS) ||
      (attacker.resolvedAbility == Ability.BLAZE && belowThirdHp && effectiveType == PokeType.FIRE) ||
      (attacker.resolvedAbility == Ability.TORRENT && belowThirdHp && effectiveType == PokeType.WATER) ||
      (attacker.resolvedAbility == Ability.SWARM && belowThirdHp && effectiveType == PokeType.BUG) ||
      (attacker.resolvedAbility == Ability.DRAGON_S_MAW && effectiveType == PokeType.DRAGON) ||
      (attacker.resolvedAbility == Ability.FLASH_FIRE && attacker.abilityIsActive && effectiveType == PokeType.FIRE) ||
      (attacker.resolvedAbility == Ability.STEELWORKER && effectiveType == PokeType.STEEL) ||
      (attacker.resolvedAbility == Ability.GORILLA_TACTICS && category == MoveCategory.PHYSICAL) ||
      (attacker.resolvedAbility == Ability.ROCKY_PAYLOAD && effectiveType == PokeType.ROCK) ||
      (attacker.resolvedAbility == Ability.SHARPNESS && move.isSlice) ||
      (attacker.resolvedAbility == Ability.FIRE_MANE && effectiveType == PokeType.FIRE) ||
      ((attacker.resolvedAbility == Ability.PLUS || attacker.resolvedAbility == Ability.MINUS) && attacker.abilityIsActive && category == MoveCategory.SPECIAL)
    return if (qualifies) 0x1800 else null
  }

  private fun solarPowerMod(attacker: BattlePokemon, category: MoveCategory, field: Battlefield): Int? {
    val qualifies = attacker.resolvedAbility == Ability.SOLAR_POWER && field.weather == Weather.SUN && category == MoveCategory.SPECIAL
    return if (qualifies) 0x1800 else null
  }

  private fun defensiveHalfMod(effectiveType: PokeType, defenderAbility: Ability): Int? {
    val qualifies = (defenderAbility == Ability.THICK_FAT && (effectiveType == PokeType.FIRE || effectiveType == PokeType.ICE)) ||
      (defenderAbility == Ability.WATER_BUBBLE && effectiveType == PokeType.FIRE) ||
      (defenderAbility == Ability.PURIFYING_SALT && effectiveType == PokeType.GHOST) ||
      (defenderAbility == Ability.HEATPROOF && effectiveType == PokeType.FIRE)
    return if (qualifies) 0x800 else null
  }

  private fun offensiveDoubleMod(effectiveType: PokeType, attacker: BattlePokemon, category: MoveCategory): Int? {
    val qualifies = (attacker.resolvedAbility == Ability.WATER_BUBBLE && effectiveType == PokeType.WATER) ||
      ((attacker.resolvedAbility == Ability.HUGE_POWER || attacker.resolvedAbility == Ability.PURE_POWER) && category == MoveCategory.PHYSICAL) ||
      (attacker.resolvedAbility == Ability.STAKEOUT && attacker.abilityIsActive)
    return if (qualifies) 0x2000 else null
  }
}
