package com.example.gta

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

// Game Constants
const val MAP_GRID_SIZE = 30
const val TILE_SIZE = 300f // 300 pixels per cell
const val WORLD_BOUND = MAP_GRID_SIZE * TILE_SIZE

enum class TileType(val walkSpeed: Float, val drivable: Boolean, val color: Color) {
    ROAD(1.0f, true, Color(0xFF23252E)),       // Dark slate
    SIDEWALK(0.9f, true, Color(0xFF4C4F5A)),   // Charcoal gray
    GRASS(0.7f, false, Color(0xFF133F24)),     // Forest green
    WATER(0.0f, false, Color(0xFF0C2442)),     // Deep navy water (deadly)
    BUILDING(0.0f, false, Color(0xFF0F1015))    // Solid block, glows with neon outlines
}

enum class WeaponType(
    val displayName: String,
    val damage: Int,
    val ammoCapacity: Int,
    val range: Float,
    val fireCooldown: Long,
    val cost: Int,
    val icon: String
) {
    FISTS("Fists", 15, -1, 55f, 300L, 0, "✊"),
    PISTOL("Colt 45", 25, 100, 350f, 400L, 250, "🔫"),
    SMG("Uzi", 20, 250, 280f, 120L, 750, "⚡"),
    SHOTGUN("Pump-Action", 15, 50, 180f, 900L, 1500, "💥"), // Multiple pellets
    RPG("Rocket Launcher", 120, 10, 500f, 1500L, 5000, "🚀")
}

enum class VehicleType(
    val displayName: String,
    val maxSpeed: Float,
    val acceleration: Float,
    val turnRate: Float, // Rotational speed rate
    val maxHealth: Float,
    val weight: Float, // Controls crash impact resistance
    val baseColor: Color,
    val isTwoWheeler: Boolean
) {
    SEDAN("Kuruma Taxi", 7.0f, 0.12f, 0.05f, 100f, 1.2f, Color(0xFFDFCC33), false),
    SPORTS("Sentinel Infernus", 11.5f, 0.22f, 0.065f, 100f, 1.1f, Color(0xFFDC143C), false),
    BIKE("PCJ 600", 9.5f, 0.25f, 0.08f, 70f, 0.5f, Color(0xFF8A2BE2), true),
    POLICE("Police Cruiser", 8.2f, 0.15f, 0.055f, 120f, 1.4f, Color(0xFF1E90FF), false),
    TANK("Rhino Tank", 3.8f, 0.05f, 0.035f, 500f, 12.0f, Color(0xFF3B533E), false)
}

enum class NPCType {
    PEDESTRIAN,
    POLICE,
    GANGSTER,
    MISSION_CONTACT // Misty, bank robbers, etc.
}

enum class NPCState {
    WANDERING,
    FLEEING,
    CHASING,
    ATTACKING
}

enum class PickupType(val icon: String, val glowColor: Color) {
    HEALTH("❤️", Color.Red),
    ARMOR("🛡️", Color(0xFF00BFFF)),
    WEAPON_PISTOL("🔫", Color.Yellow),
    WEAPON_SMG("⚡", Color.Green),
    WEAPON_SHOTGUN("💥", Color.Magenta),
    WEAPON_RPG("🚀", Color.Cyan),
    MONEY("💰", Color(0xFF228B22))
}

enum class MissionId(val displayName: String, val reward: Int, val description: String) {
    NONE("No Mission", 0, "Explore retro Liberty City!"),
    LUIGI_GIRLS("Luigi's Girls", 1500, "Steal a Sedan, pick up Misty from the clinic, and drop her at Luigi's Club!"),
    PUMP_ACTION("Pump-Action Payout", 3000, "Retrieve the secret shotgun from the north alley, and destroy the rival gang wagon!"),
    GETAWAY("The Getaway Bank Heist", 5000, "Drive bank robbers to Liberty Bank, wait for the heist, and slip the 3-star wanted level at the Pay 'n' Spray!"),
    DECOY("Decoy Heavy Armor", 8000, "Infiltrate military zones, hijack the Rhino Tank, and survive a 5-star FBI pursuit for 70 seconds!"),
    FINAL_EXCHANGE("The Final Exchange", 20000, "Ambush rival Cartel guards at the docks, confront the heavy threat, and blow up the getaway Helicopter!")
}

enum class MissionStep {
    NOT_STARTED,
    TALK_BRIEF,
    LUIGI_GET_CAR,
    LUIGI_PICK_MISTY,
    LUIGI_DROP_CLUB,
    PUMP_GET_SHOTGUN,
    PUMP_DESTROY_CAR,
    GETAWAY_HEIST_WAIT,
    GETAWAY_ESC_SPRAY,
    GETAWAY_SAFEHOUSE,
    DECOY_SURVIVE,
    FINAL_KILL_GUARDS,
    FINAL_DESTROY_HELI,
    COMPLETED
}

// Data Entities
data class Vector2D(var x: Float = 0f, var y: Float = 0f) {
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
    fun normalize() {
        val l = length()
        if (l > 0f) {
            x /= l
            y /= l
        }
    }
}

data class Player(
    var x: Float = 1500f, // Centered safely in middle of block
    var y: Float = 1500f,
    var angle: Float = 0f,
    var health: Int = 100,
    var armor: Int = 0,
    var cash: Int = 500,
    var activeWeapon: WeaponType = WeaponType.FISTS,
    val weaponsInventory: MutableMap<WeaponType, Int> = mutableMapOf(WeaponType.FISTS to -1), // Weapons owned & ammo
    var isDriving: Boolean = false,
    var drivingVehicleIndex: Int = -1
)

data class Vehicle(
    val type: VehicleType,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var speed: Float = 0f,
    var health: Float = 100f,
    var containsPlayer: Boolean = false,
    val id: Int = Random.nextInt(100000),
    var turretAngle: Float = 0f, // Used ONLY for the Tank turret
    var speedMultiplier: Float = 1.0f, // Wet/Grass reduction
    var isTraffic: Boolean = false,
    var trafficTargetAngle: Float = 0f,
    var honkCooldown: Float = 0f,
    var hasDriverNpc: Boolean = false
)

data class NPC(
    val type: NPCType,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var health: Int = 80,
    var maxHealth: Int = 80,
    var speed: Float = 1.2f,
    var targetX: Float = 0f,
    var targetY: Float = 0f,
    var state: NPCState = NPCState.WANDERING,
    var isDriving: Boolean = false,
    var drivingVehicleId: Int = -1,
    var changeStateCooldown: Long = 0L,
    var isHostile: Boolean = false,
    val id: Int = Random.nextInt(10000),
    var headingToRoutine: Boolean = false,
    var routineTargetX: Float = 0f,
    var routineTargetY: Float = 0f,
    var activityText: String = "Wandering",
    var activityEmoji: String = "🚶",
    var activityDuration: Float = 0f,
    var callPoliceTimer: Float = 0f,
    var panicTimer: Float = 0f
)

data class Projectile(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val isPlayerBullet: Boolean,
    val damage: Int,
    val isRocket: Boolean,
    var remainingRange: Float,
    val id: Int = Random.nextInt()
)

data class Particle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    var life: Float, // 1.0 down to 0.0
    val decay: Float,
    val isExp: Boolean = false
)

data class Pickup(
    val type: PickupType,
    var x: Float,
    var y: Float,
    val amountOrWeapon: Int = 100,
    var active: Boolean = true,
    val id: Int = Random.nextInt()
)

data class SkidMark(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    var alpha: Float = 0.6f
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float = 1.0f, // 1.0 down to 0.0
    val id: Int = Random.nextInt()
)
