package com.example.gta

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.*
import kotlin.random.Random

enum class CameraViewMode {
    CLASSIC_2D,
    RADIAL_3D,
    CHASE_3D // GTA III behind-the-person chase camera
}

sealed class RenderItem(val sortDist: Float) {
    class BuildingItem(val gx: Int, val gy: Int, dist: Float) : RenderItem(dist)
    class VehicleItem(val car: Vehicle, dist: Float) : RenderItem(dist)
    class NPCItem(val npc: NPC, dist: Float) : RenderItem(dist)
    class PlayerItem(val pl: Player, dist: Float) : RenderItem(dist)
    class ProjectileItem(val proj: Projectile, dist: Float) : RenderItem(dist)
    class HeliItem(dist: Float) : RenderItem(dist)
}

class GtaEngine {

    // Main Reactive States
    var player by mutableStateOf(Player())
    var currentMissionId by mutableStateOf(MissionId.NONE)
    var currentMissionStep by mutableStateOf(MissionStep.NOT_STARTED)
    var missionTimer by mutableStateOf(0) // Timed objectives (seconds)
    var missionStatusText by mutableStateOf("Explore retro Liberty City!")
    var wantedStars by mutableStateOf(0)
    var scoreCash by mutableStateOf(500)
    var systemTimeHours by mutableStateOf(8)
    var systemTimeMinutes by mutableStateOf(0)
    var showBriefScreen by mutableStateOf<MissionId?>(null)
    var isWasted by mutableStateOf(false)
    var isBusted by mutableStateOf(false)
    var gameCompleted by mutableStateOf(false)
    var shakeDuration by mutableStateOf(0f)
    var currentRadioStation by mutableStateOf(0) // Index of radio station

    val radioStations = listOf("HEAD RADIO", "LIPS 106", "DOUBLE CLEF FM", "RADIO DEL CORAZON")

    // Play Field entity lists
    val vehicles = mutableStateListOf<Vehicle>()
    val npcs = mutableStateListOf<NPC>()
    val projectiles = mutableStateListOf<Projectile>()
    val pickups = mutableStateListOf<Pickup>()
    val particles = CopyOnWriteArrayList<Particle>() // Particle collections
    val skidMarks = mutableStateListOf<SkidMark>()
    val floatingTexts = mutableStateListOf<FloatingText>()

    // Mission targets or pointers on map
    var activeTargetX by mutableStateOf(-1f)
    var activeTargetY by mutableStateOf(-1f)
    var activeTargetIcon by mutableStateOf("")

    // Heli stats for the final mission boss Catalina!
    var heliHealth by mutableStateOf(0f)
    var heliX by mutableStateOf(0f)
    var heliY by mutableStateOf(0f)
    var heliSpawned by mutableStateOf(false)

    // 3D Rendering Setting Parameters
    var cameraViewMode by mutableStateOf(CameraViewMode.CHASE_3D)
    var use3DMode by mutableStateOf(true)
    var perspectiveFactor by mutableStateOf(0.0017f)
    var buildingHeightMultiplier by mutableStateOf(1.0f)
    var timeOfDayShadows by mutableStateOf(true)

    private var timeTickInterval = 0f
    private var spawnNPCCooldown = 0L
    private var copCarSpawnCooldown = 0L
    private var secondTimerAccumulator = 0f
    private var wantedCooldownTimer = 0f

    // Controller input vectors
    private var moveJoystickX = 0f
    private var moveJoystickY = 0f
    var isFiring = false
    private var fireCooldownRemaining = 0L

    init {
        resetGameWorld()
    }

    fun resetGameWorld() {
        player = Player(x = 1500f, y = 1500f) // Near Safehouse grid 5, 5
        wantedStars = 0
        scoreCash = 500
        currentMissionId = MissionId.NONE
        currentMissionStep = MissionStep.NOT_STARTED
        missionTimer = 0
        isWasted = false
        isBusted = false
        gameCompleted = false
        heliSpawned = false
        activeTargetX = -1f
        activeTargetY = -1f

        vehicles.clear()
        npcs.clear()
        projectiles.clear()
        pickups.clear()
        particles.clear()
        skidMarks.clear()
        floatingTexts.clear()

        // Place static parked Vehicles!
        spawnVehicle(VehicleType.SEDAN, 1600f, 1700f, 0f) // Near Safehouse
        spawnVehicle(VehicleType.SPORTS, 1300f, 1300f, PI.toFloat() / 2f) 
        spawnVehicle(VehicleType.BIKE, 1500f, 1350f, -PI.toFloat() / 4f)
        
        spawnVehicle(VehicleType.SEDAN, 4650f, 4750f, 0f) // Near Phone Booth (15,15)
        spawnVehicle(VehicleType.SPORTS, 7600f, 3200f, PI.toFloat()) // Near Pay 'n' Spray

        // Add weapons in inventory to start
        player.weaponsInventory[WeaponType.FISTS] = -1 // Infinite slot
        player.weaponsInventory[WeaponType.PISTOL] = 30 // Starting bullets

        // Populate initial pickups
        spawnPickup(PickupType.HEALTH, 1700f, 1400f)
        spawnPickup(PickupType.ARMOR, 1200f, 1500f)
        spawnPickup(PickupType.WEAPON_SMG, 3050f, 7550f, 120) // Near Ammu-Nation (10, 25)
        spawnPickup(PickupType.WEAPON_RPG, 8450f, 1550f, 5) // Secret weapon at military base (28, 5)

        // Spawn some pedestrians dynamically
        repopulateNPCs(force = true)
    }

    fun setJoystickInput(x: Float, y: Float) {
        moveJoystickX = x
        moveJoystickY = y
    }

    // Spawn Helpers
    fun spawnVehicle(type: VehicleType, x: Float, y: Float, angle: Float, isAIPolice: Boolean = false): Vehicle {
        val car = Vehicle(type, x, y, angle)
        vehicles.add(car)
        return car
    }

    private fun spawnPickup(type: PickupType, x: Float, y: Float, amountOrWeapon: Int = 100) {
        pickups.add(Pickup(type, x, y, amountOrWeapon))
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, color: Color) {
        floatingTexts.add(FloatingText(x, y, text, color))
    }

    fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, color: Color, size: Float, life: Float, decay: Float, isExp: Boolean = false) {
        particles.add(Particle(x, y, vx, vy, color, size, life, decay, isExp))
    }

    // Main Map generator tile query
    fun isRoadCell(cellX: Int, cellY: Int): Boolean {
        if (cellX <= 0 || cellY <= 0 || cellX >= MAP_GRID_SIZE - 1 || cellY >= MAP_GRID_SIZE - 1) {
            return false
        }
        // Main Road arteries
        if (cellY == 6 || cellY == 14 || cellY == 22) return true
        if (cellX == 7 || cellX == 15 || cellX == 23) return true

        // Special mission corridors
        if ((cellX == 15 || cellX == 16) && (cellY in 3..15)) return true
        if (cellY == 3 && cellX in 7..23) return true
        if (cellY == 27 && cellX in 3..27) return true
        if (cellX == 3 && cellY in 14..27) return true
        if (cellX == 27 && cellY in 6..27) return true

        // Ammu-Nation / Banks / PayNSpray open tarmac roads
        if ((cellX in 9..11) && cellY == 25) return true
        if ((cellX in 22..24) && cellY == 17) return true
        if (cellX == 25 && cellY in 9..11) return true

        return false
    }

    fun isNearRoad(cellX: Int, cellY: Int): Boolean {
        for (dx in -1..1) {
            for (dy in -1..1) {
                if (dx == 0 && dy == 0) continue
                val nx = cellX + dx
                val ny = cellY + dy
                if (nx in 0 until MAP_GRID_SIZE && ny in 0 until MAP_GRID_SIZE) {
                    if (isRoadCell(nx, ny)) return true
                }
            }
        }
        return false
    }

    fun getTileBase(cellX: Int, cellY: Int): TileType {
        if (cellX <= 0 || cellY <= 0 || cellX >= MAP_GRID_SIZE - 1 || cellY >= MAP_GRID_SIZE - 1) {
            return TileType.WATER
        }
        
        if (isRoadCell(cellX, cellY)) {
            return TileType.ROAD
        }

        // Sidewalk line borders
        if (isNearRoad(cellX, cellY)) {
            return TileType.SIDEWALK
        }

        // Concrete buildings block movement list
        if ((cellX in 2..5) && (cellY in 2..4)) return TileType.BUILDING
        if ((cellX in 9..13) && (cellY in 2..4)) return TileType.BUILDING
        if ((cellX in 17..21) && (cellY in 2..4)) return TileType.BUILDING
        if ((cellX in 2..5) && (cellY in 8..12)) return TileType.BUILDING
        if ((cellX in 9..13) && (cellY in 8..12)) return TileType.BUILDING
        if ((cellX in 17..21) && (cellY in 8..12)) return TileType.BUILDING
        if ((cellX in 25..27) && (cellY in 2..4)) return TileType.BUILDING

        if ((cellX in 2..5) && (cellY in 16..20)) return TileType.BUILDING
        if ((cellX in 9..13) && (cellY in 16..20)) return TileType.BUILDING
        if ((cellX in 17..21) && (cellY in 16..20)) return TileType.BUILDING
        if ((cellX in 25..27) && (cellY in 16..20)) return TileType.BUILDING

        if ((cellX in 9..13) && (cellY in 24..24)) return TileType.BUILDING
        if ((cellX in 17..21) && (cellY in 24..26)) return TileType.BUILDING

        return TileType.GRASS
    }

    fun getTileAtPixel(px: Float, py: Float): TileType {
        val cx = (px / TILE_SIZE).toInt().coerceIn(0, MAP_GRID_SIZE - 1)
        val cy = (py / TILE_SIZE).toInt().coerceIn(0, MAP_GRID_SIZE - 1)
        return getTileBase(cx, cy)
    }

    fun isMovementSolid(px: Float, py: Float): Boolean {
        if (px < 0 || px >= WORLD_BOUND || py < 0 || py >= WORLD_BOUND) return true
        val tile = getTileAtPixel(px, py)
        return tile == TileType.BUILDING
    }

    // MAIN GAME FRAME UPDATE TICK
    fun updateFrame(deltaTimeMs: Long) {
        if (isWasted || isBusted || gameCompleted) return

        val dt = deltaTimeMs / 1000f

        // 1. Clock update
        timeTickInterval += dt
        if (timeTickInterval >= 2f) { // Each 2 real seconds is 1 in-game minute
            timeTickInterval = 0f
            systemTimeMinutes++
            if (systemTimeMinutes >= 60) {
                systemTimeMinutes = 0
                systemTimeHours++
                if (systemTimeHours >= 24) systemTimeHours = 0
            }
        }

        // 2. Reduce camera shake intensity
        if (shakeDuration > 0) {
            shakeDuration -= dt
        }

        // 3. Process wanted level timer fade out (1 star only, if avoiding police)
        if (wantedStars == 1) {
            wantedCooldownTimer += dt
            if (wantedCooldownTimer >= 20f) {
                wantedStars = 0
                wantedCooldownTimer = 0f
                spawnFloatingText(player.x, player.y - 40f, "WANTED LEVEL CLEARED", Color.Green)
            }
        } else {
            wantedCooldownTimer = 0f
        }

        // 4. Update core simulation ticks
        updatePlayerMovement(dt)
        updateVehicles(dt)
        updateNPCs(dt)
        updateProjectiles(dt)
        updateParticles(dt)
        updatePickups()
        updateMissionLogic(dt)

        // 5. Fire Weapons checking
        if (fireCooldownRemaining > 0) {
            fireCooldownRemaining = (fireCooldownRemaining - deltaTimeMs).coerceAtLeast(0L)
        }
        if (isFiring && fireCooldownRemaining == 0L) {
            triggerWeaponShoot()
        }

        // 6. Spawn environmental traffic and cops
        repopulateNPCs(force = false)
        handlePoliceSpawns(dt)
    }

    // PLAYER MOVEMENT AND INTERACTION STATE
    private fun updatePlayerMovement(dt: Float) {
        if (player.isDriving) {
            val carIdx = player.drivingVehicleIndex
            if (carIdx in vehicles.indices) {
                val car = vehicles[carIdx]
                // Player coordinates track the vehicle they are driving
                player.x = car.x
                player.y = car.y
                player.angle = car.angle

                // Handle driving inputs
                val inputMag = sqrt(moveJoystickX * moveJoystickX + moveJoystickY * moveJoystickY)
                if (inputMag > 0.15f) {
                    val driveTargetAngle = atan2(moveJoystickY, moveJoystickX)
                    
                    // Steer vehicle based on joystick direction offset
                    var steerDiff = driveTargetAngle - car.angle
                    // Normalize steering angle
                    while (steerDiff < -PI) steerDiff += (2 * PI).toFloat()
                    while (steerDiff > PI) steerDiff -= (2 * PI).toFloat()

                    // Turn left/right relative to forward motion
                    val speedFactor = (abs(car.speed) / car.type.maxSpeed).coerceIn(0.2f, 1.0f)
                    val turnAmount = steerDiff.coerceIn(-car.type.turnRate, car.type.turnRate) * speedFactor * 0.9f
                    car.angle += turnAmount

                    // Steer acceleration check
                    // If joystick matches car path, accelerate, else brake/reverse
                    val cosMatch = cos(steerDiff)
                    if (cosMatch > 0.3f) {
                        car.speed = (car.speed + car.type.acceleration * car.speedMultiplier * inputMag * 40f * dt)
                            .coerceAtMost(car.type.maxSpeed)
                    } else if (cosMatch < -0.5f) {
                        // Reverse or hard brake
                        car.speed = (car.speed - car.type.acceleration * 1.5f * 40f * dt)
                            .coerceAtLeast(-car.type.maxSpeed * 0.4f)
                        
                        // Add some skid marks if in high speed reverse/handbrake
                        if (abs(car.speed) > 3.5f && Random.nextInt(100) < 25) {
                            addSkidMark(car.x, car.y, car.angle)
                        }
                    }
                } else {
                    // Drift deceleration (engine brake friction)
                    val deccel = 1.2f * dt
                    if (car.speed > 0) car.speed = (car.speed - deccel).coerceAtLeast(0f)
                    else if (car.speed < 0) car.speed = (car.speed + deccel).coerceAtMost(0f)
                }

                // Apply engine volume rumble, shake and particle smoke based on speed / collision
                if (car.health < 40f && Random.nextInt(100) < 15) {
                    // Emits gray smoke from engine block (front of car)
                    val frontX = car.x + cos(car.angle) * 35f
                    val frontY = car.y + sin(car.angle) * 35f
                    spawnParticle(frontX, frontY, Random.nextFloat() * 1.0f - 0.5f, -Random.nextFloat() * 1.5f - 0.5f, Color.Gray, 12f, 1.0f, 0.05f)
                }
                if (car.health < 20f) {
                    // Car is on fire! Drains car health and emits fire particles
                    car.health -= 4f * dt
                    if (Random.nextInt(100) < 25) {
                        val frontX = car.x + cos(car.angle) * 35f
                        val frontY = car.y + sin(car.angle) * 35f
                        // Sparks and flames
                        spawnParticle(frontX, frontY, Random.nextFloat() * 1.2f - 0.6f, -Random.nextFloat() * 1.0f - 0.5f, Color(0xFFFF4500), 16f, 0.8f, 0.08f)
                    }
                    if (car.health <= 0f) {
                        explodeVehicle(car)
                    }
                }
            } else {
                // If index invalid, reset player state
                player.isDriving = false
                player.drivingVehicleIndex = -1
            }
        } else {
            // Player walks
            val inputMag = sqrt(moveJoystickX * moveJoystickX + moveJoystickY * moveJoystickY)
            if (inputMag > 0.15f) {
                player.angle = atan2(moveJoystickY, moveJoystickX)
                val walkSpeedMultiplier = getTileAtPixel(player.x, player.y).walkSpeed
                val walkSpeed = 190f * walkSpeedMultiplier * inputMag * dt
                
                val nextX = player.x + cos(player.angle) * walkSpeed
                val nextY = player.y + sin(player.angle) * walkSpeed

                // Check building walls collision
                if (!isMovementSolid(nextX, nextY)) {
                    player.x = nextX
                    player.y = nextY
                } else {
                    // Slide along axes
                    if (!isMovementSolid(nextX, player.y)) {
                        player.x = nextX
                    } else if (!isMovementSolid(player.x, nextY)) {
                        player.y = nextY
                    }
                }
            }
        }

        // Water death zone checking
        val currentTile = getTileAtPixel(player.x, player.y)
        if (currentTile == TileType.WATER) {
            takePlayerDamage(100, "Wasted on Portland Docks!")
        }
    }

    // VEHICLE MANIPULATION AND CRASH PHYSICS
    private fun updateVehicles(dt: Float) {
        val iterator = vehicles.listIterator()
        while (iterator.hasNext()) {
            val car = iterator.next()

            // Apply Traffic AI control if is traffic
            if (car.isTraffic && !car.containsPlayer && car.health > 0f) {
                updateTrafficAI(car, dt)
            }

            // Skip updating player driven car positions since it's handles or moved directly
            // Wait, actually let's update ALL vehicle coordinates based on speed, including player car!
            val speedFactorX = cos(car.angle) * car.speed * 60f * dt
            val speedFactorY = sin(car.angle) * car.speed * 60f * dt
            val nextX = car.x + speedFactorX
            val nextY = car.y + speedFactorY

            // Tile Speed multiplier
            val tileType = getTileAtPixel(car.x, car.y)
            car.speedMultiplier = if (tileType == TileType.GRASS) 0.55f else 1.0f

            // Check walls collision
            if (!isMovementSolid(nextX, nextY)) {
                car.x = nextX
                car.y = nextY
            } else {
                // Bounce and damage car
                val impactForce = abs(car.speed)
                if (impactForce > 2.0f) {
                    car.health = (car.health - impactForce * 6.0f).coerceAtLeast(0f)
                    shakeDuration = 0.25f
                    RetroSoundSynth.playExplosion()
                    
                    // Create particles at front collision points
                    val bumpX = car.x + cos(car.angle) * 30f
                    val bumpY = car.y + sin(car.angle) * 30f
                    for (i in 0..6) {
                        spawnParticle(bumpX, bumpY, Random.nextFloat() * 4f - 2f, Random.nextFloat() * 4f - 2f, Color.Yellow, 6f, 0.7f, 0.08f)
                    }

                    if (car.containsPlayer) {
                        takePlayerDamage((impactForce * 4).toInt(), "Vehicle Collision!")
                    }
                }
                car.speed = -car.speed * 0.45f // Reverse bounce
            }

            // If car falls in water, immediately explode it
            if (tileType == TileType.WATER) {
                car.health = 0f
                explodeVehicle(car)
            }

            // Automatically explode car if dead
            if (car.health <= 0f) {
                // If player is inside, they are wasted
                if (car.containsPlayer) {
                    takePlayerDamage(100, "Exploded in Kuruma!")
                }
                explodeVehicle(car)
                iterator.remove()
                continue
            }
        }
    }

    // NPC AI STATE ACTIONS
    private fun updateNPCs(dt: Float) {
        val iterator = npcs.listIterator()
        while (iterator.hasNext()) {
            val npc = iterator.next()

            // Handle death
            if (npc.health <= 0) {
                // Create blood pool splatters
                for (i in 0..5) {
                    spawnParticle(npc.x, npc.y, Random.nextFloat() * 2f - 1f, Random.nextFloat() * 2f - 1f, Color(0xFF8B0000), 10f, 1f, 0.02f)
                }
                // Reward cash or ammo!
                val dropCash = Random.nextInt(100, 450)
                scoreCash += dropCash
                spawnFloatingText(npc.x, npc.y - 20f, "+$$dropCash", Color.Green)

                // High chances of weapon drop if gangster or cop
                if (npc.type == NPCType.POLICE && Random.nextInt(100) < 30) {
                    spawnPickup(PickupType.WEAPON_PISTOL, npc.x, npc.y, 25)
                } else if (npc.type == NPCType.GANGSTER && Random.nextInt(100) < 35) {
                    spawnPickup(PickupType.WEAPON_SMG, npc.x, npc.y, 60)
                } else {
                    spawnPickup(PickupType.MONEY, npc.x, npc.y, dropCash)
                }

                // If cop was killed, increment player wanted stars!
                if (npc.type == NPCType.POLICE) {
                    wantedStars = (wantedStars + 2).coerceAtMost(6)
                    spawnFloatingText(npc.x, npc.y - 40f, "POLICE FATAL - WANTED LEVEL UP!", Color.Yellow)
                }

                iterator.remove()
                continue
            }

            npc.changeStateCooldown -= (dt * 1000).toLong()

            // State decrement and timers
            if (npc.panicTimer > 0f) {
                npc.panicTimer -= dt
                if (npc.panicTimer <= 0f) {
                    npc.state = NPCState.WANDERING
                    npc.speed = 1.0f
                    npc.activityText = "Wandering"
                    npc.activityEmoji = "🚶"
                }
            }

            if (npc.callPoliceTimer > 0f) {
                npc.callPoliceTimer -= dt
                if (npc.callPoliceTimer <= 0f) {
                    // Report completed! Increase player wanted level
                    val raised = (wantedStars + 1).coerceAtMost(6)
                    wantedStars = if (wantedStars == 0) 2 else raised
                    RetroSoundSynth.playCarHorn()
                    spawnFloatingText(npc.x, npc.y - 45f, "POLICE DISPATCHED! 🚨", Color.Red)
                    npc.state = NPCState.FLEEING
                    npc.panicTimer = 10f
                    npc.speed = 3.6f
                }
            }

            // Distance calculations to player
            val dx = player.x - npc.x
            val dy = player.y - npc.y
            val distToPlayer = sqrt(dx * dx + dy * dy)

            // --- REACT REALISTICALLY TO PLAYER ACTIONS ---
            // 1. Fleeing from loud gunfire and reporting if witnessed
            val playerShootingCrime = isFiring && player.activeWeapon != WeaponType.FISTS
            if (playerShootingCrime && distToPlayer < 400f && npc.panicTimer <= 0f && npc.type == NPCType.PEDESTRIAN) {
                npc.state = NPCState.FLEEING
                npc.panicTimer = 10f
                npc.speed = 3.6f
                npc.angle = atan2(-dy, -dx) + (Random.nextFloat() * 0.4f - 0.2f)
                
                val screamingText = listOf("OH MY GOD!", "GUNS! DUCK!", "HELP ME!", "RUN!", "POLICE!").random()
                spawnFloatingText(npc.x, npc.y - 30f, "$screamingText 🚨", Color.Yellow)
                
                if (Random.nextFloat() < 0.45f && npc.callPoliceTimer <= 0f && wantedStars < 4) {
                    npc.callPoliceTimer = 3.2f
                    npc.activityText = "Calling 911"
                    npc.activityEmoji = "📱"
                    spawnFloatingText(npc.x, npc.y - 15f, "CALLING 911! 📱", Color.Red)
                }
            }

            // 2. Dive/Flee from reckless, high-speed player driving
            if (player.isDriving && npc.panicTimer <= 0f && npc.type == NPCType.PEDESTRIAN) {
                val car = vehicles[player.drivingVehicleIndex]
                val carDx = npc.x - car.x
                val carDy = npc.y - car.y
                val distToCar = sqrt(carDx * carDx + carDy * carDy)
                
                if (distToCar < 150f && abs(car.speed) > 4.5f) {
                    npc.state = NPCState.FLEEING
                    npc.panicTimer = 6f
                    npc.speed = 4.0f
                    npc.angle = atan2(carDy, carDx) + (if (Random.nextBoolean()) PI.toFloat() / 2f else -PI.toFloat() / 2f)
                    npc.activityText = "Dodge Car"
                    npc.activityEmoji = "😱"
                    spawnFloatingText(npc.x, npc.y - 20f, "CRAZY DRIVER! 🚗💨", Color(0xFFDFCC33))
                }
            }

            // --- AMBIENT ACTIVITY & SCHEDULING ---
            if (npc.type == NPCType.PEDESTRIAN && npc.state == NPCState.WANDERING && npc.panicTimer <= 0f && npc.callPoliceTimer <= 0f) {
                
                // Pedestrians gossiping / talking if they bump into others
                if (npc.activityDuration <= 0f && Random.nextFloat() < 0.05f) {
                    val peer = npcs.firstOrNull {
                        it.id != npc.id && it.type == NPCType.PEDESTRIAN &&
                        it.state == NPCState.WANDERING && it.panicTimer <= 0f &&
                        it.callPoliceTimer <= 0f && sqrt((it.x - npc.x) * (it.x - npc.x) + (it.y - npc.y) * (it.y - npc.y)) < 65f
                    }
                    if (peer != null) {
                        npc.speed = 0f
                        peer.speed = 0f
                        npc.activityText = "Talking Gossip"
                        npc.activityEmoji = "💬"
                        npc.activityDuration = 6f
                        peer.activityText = "Talking Gossip"
                        peer.activityEmoji = "💬"
                        peer.activityDuration = 6f
                        
                        val angleToPeer = atan2(peer.y - npc.y, peer.x - npc.x)
                        npc.angle = angleToPeer
                        peer.angle = angleToPeer + PI.toFloat()
                        
                        spawnFloatingText(npc.x, npc.y - 25f, "Chatting... 💬", Color.LightGray)
                    }
                }

                // If currently heading or progressing towards a schedule routine destination
                if (npc.headingToRoutine) {
                    val rDx = npc.routineTargetX - npc.x
                    val rDy = npc.routineTargetY - npc.y
                    val rDist = sqrt(rDx * rDx + rDy * rDy)
                    
                    if (rDist < 45f) {
                        npc.headingToRoutine = false
                        npc.speed = 0f
                        npc.activityDuration = Random.nextFloat() * 10f + 10f
                    } else {
                        npc.angle = atan2(rDy, rDx)
                        npc.speed = 1.0f
                    }
                } else if (npc.activityDuration > 0f) {
                    npc.activityDuration -= dt
                    npc.speed = 0f
                    if (npc.activityDuration <= 0f) {
                        assignNPCDailyRoutine(npc, systemTimeHours)
                    }
                }
            }

            // Dynamic State Machine based on NPCTypes
            when (npc.type) {
                NPCType.PEDESTRIAN -> {
                    if (npc.state == NPCState.FLEEING) {
                        // Move rapidly away
                        if (npc.panicTimer > 0f) {
                            npc.speed = 3.6f
                        } else {
                            npc.state = NPCState.WANDERING
                        }
                    } else if (npc.activityDuration <= 0f && !npc.headingToRoutine) {
                        // Wander aimlessly
                        npc.speed = 1.0f
                        if (npc.changeStateCooldown <= 0) {
                            npc.angle = Random.nextFloat() * 2f * PI.toFloat()
                            npc.changeStateCooldown = Random.nextLong(3000, 8000)
                        }
                    }
                }
                NPCType.GANGSTER -> {
                    // Attack player if hostile and inside view
                    if (npc.isHostile && distToPlayer < 300f) {
                        npc.state = NPCState.ATTACKING
                        npc.angle = atan2(dy, dx)
                        npc.speed = 0.5f // Walk slowly looking at player

                        // Shoot at player intermittently
                        if (npc.changeStateCooldown <= 0) {
                            shootNPCBullet(npc, WeaponType.SMG)
                            npc.changeStateCooldown = Random.nextLong(500, 1000)
                        }
                    } else {
                        // Ambient Gangster behavior: Scan for police, attack cops!
                        val closestCop = npcs.filter { it.type == NPCType.POLICE && it.health > 0 }.minByOrNull {
                            sqrt((it.x - npc.x) * (it.x - npc.x) + (it.y - npc.y) * (it.y - npc.y))
                        }
                        if (closestCop != null && sqrt((closestCop.x - npc.x) * (closestCop.x - npc.x) + (closestCop.y - npc.y) * (closestCop.y - npc.y)) < 260f) {
                            npc.state = NPCState.ATTACKING
                            npc.angle = atan2(closestCop.y - npc.y, closestCop.x - npc.x)
                            npc.speed = 0.4f
                            
                            if (npc.changeStateCooldown <= 0) {
                                shootNPCBullet(npc, WeaponType.SMG)
                                npc.changeStateCooldown = Random.nextLong(800, 1300)
                                spawnFloatingText(npc.x, npc.y - 25f, "DIE COPERS! 💥", Color.Magenta)
                            }
                        } else {
                            npc.speed = 1.2f
                            if (npc.changeStateCooldown <= 0) {
                                npc.angle = Random.nextFloat() * 2f * PI.toFloat()
                                npc.changeStateCooldown = Random.nextLong(4000, 9000)
                            }
                        }
                    }
                }
                NPCType.POLICE -> {
                    if (wantedStars > 0) {
                        npc.state = NPCState.CHASING
                        npc.angle = atan2(dy, dx)
                        npc.speed = 4.2f

                        // Shoot if somewhat close
                        if (distToPlayer in 150f..380f && npc.changeStateCooldown <= 0) {
                            shootNPCBullet(npc, WeaponType.PISTOL)
                            npc.changeStateCooldown = Random.nextLong(900, 1400)
                        }

                        // Arrest on touch if foot player slows down
                        if (distToPlayer < 45f && !player.isDriving) {
                            // Arrest player! Trigger busted
                            arrestPlayer()
                        }
                    } else {
                        // Ambient Police Behavior: Chase nearby gangsters!
                        val closestMob = npcs.filter { it.type == NPCType.GANGSTER && it.health > 0 }.minByOrNull {
                            sqrt((it.x - npc.x) * (it.x - npc.x) + (it.y - npc.y) * (it.y - npc.y))
                        }
                        if (closestMob != null && sqrt((closestMob.x - npc.x) * (closestMob.x - npc.x) + (closestMob.y - npc.y) * (closestMob.y - npc.y)) < 280f) {
                            npc.state = NPCState.CHASING
                            npc.angle = atan2(closestMob.y - npc.y, closestMob.x - npc.x)
                            npc.speed = 3.8f
                            
                            // Shoot gangster
                            if (npc.changeStateCooldown <= 0) {
                                shootNPCBullet(npc, WeaponType.PISTOL)
                                npc.changeStateCooldown = Random.nextLong(900, 1400)
                                spawnFloatingText(npc.x, npc.y - 25f, "POLICE FIRE! 🔫", Color(0xFF1E90FF))
                            }
                        } else {
                            // Normal patrol cop walks around
                            npc.speed = 1.3f
                            if (npc.changeStateCooldown <= 0) {
                                npc.angle = Random.nextFloat() * 2f * PI.toFloat()
                                npc.changeStateCooldown = Random.nextLong(6000, 12000)
                            }
                        }
                    }
                }
                NPCType.MISSION_CONTACT -> {
                    npc.speed = 0f
                }
            }

            // Move the NPC
            val nextX = npc.x + cos(npc.angle) * npc.speed * 60f * dt
            val nextY = npc.y + sin(npc.angle) * npc.speed * 60f * dt

            if (!isMovementSolid(nextX, nextY)) {
                npc.x = nextX
                npc.y = nextY
            } else {
                npc.angle += PI.toFloat() / 2f // Turn away from wall
            }

            // Damage from player car runovers!
            if (player.isDriving) {
                val car = vehicles[player.drivingVehicleIndex]
                val carDistX = npc.x - car.x
                val carDistY = npc.y - car.y
                val carDist = sqrt(carDistX * carDistX + carDistY * carDistY)
                if (carDist < 60f && abs(car.speed) > 2.0f) {
                    npc.health -= (abs(car.speed) * 16).toInt()
                    spawnFloatingText(npc.x, npc.y, "CRUNCH", Color.Red)
                    // Trigger wanted point
                    if (wantedStars == 0) wantedStars = 1
                }
            }
        }
    }

    private fun assignNPCDailyRoutine(npc: NPC, hour: Int) {
        npc.headingToRoutine = true
        npc.activityDuration = Random.nextFloat() * 12f + 8f
        
        when (hour) {
            in 6..9 -> { 
                npc.activityText = "Morning Commute"
                npc.activityEmoji = "☕"
                npc.speed = 1.2f
                val bx = Random.nextInt(2, 28)
                val by = Random.nextInt(2, 28)
                npc.routineTargetX = bx * TILE_SIZE + TILE_SIZE / 2f
                npc.routineTargetY = by * TILE_SIZE + TILE_SIZE / 2f
            }
            in 10..16 -> { 
                if (Random.nextBoolean()) {
                    npc.activityText = "Going to Office"
                    npc.activityEmoji = "💼"
                    npc.speed = 1.0f
                    val bx = listOf(3, 11, 19, 26).random()
                    val by = listOf(3, 10, 18).random()
                    npc.routineTargetX = bx * TILE_SIZE + TILE_SIZE / 2f
                    npc.routineTargetY = by * TILE_SIZE + TILE_SIZE / 2f
                } else {
                    npc.activityText = "Buying Food"
                    npc.activityEmoji = "🍕"
                    npc.speed = 1.1f
                    npc.routineTargetX = 10 * TILE_SIZE + TILE_SIZE / 2f 
                    npc.routineTargetY = 25 * TILE_SIZE + TILE_SIZE / 2f
                }
            }
            in 17..20 -> { 
                npc.activityText = "Evening Shopping"
                npc.activityEmoji = "🛍️"
                npc.speed = 1.0f
                npc.routineTargetX = player.x + Random.nextFloat() * 500f - 250f
                npc.routineTargetY = player.y + Random.nextFloat() * 500f - 250f
            }
            else -> { 
                npc.activityText = "Heading Home"
                npc.activityEmoji = "🏠"
                npc.speed = 0.9f
                npc.routineTargetX = Random.nextInt(1, 4) * TILE_SIZE + TILE_SIZE / 2f
                npc.routineTargetY = Random.nextInt(1, 4) * TILE_SIZE + TILE_SIZE / 2f
            }
        }
    }

    private fun updateTrafficAI(car: Vehicle, dt: Float) {
        var obstacleAhead = false
        
        for (other in vehicles) {
            if (other.id != car.id) {
                val dx = other.x - car.x
                val dy = other.y - car.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 130f) {
                    val dot = dx * cos(car.angle) + dy * sin(car.angle)
                    if (dot > 0f) {
                        obstacleAhead = true
                        break
                    }
                }
            }
        }
        
        if (!obstacleAhead) {
            val pDx = player.x - car.x
            val pDy = player.y - car.y
            val pDist = sqrt(pDx * pDx + pDy * pDy)
            if (pDist < 125f) {
                val dot = pDx * cos(car.angle) + pDy * sin(car.angle)
                if (dot > 0f) {
                    obstacleAhead = true
                }
            }
        }
        
        if (!obstacleAhead) {
            for (npc in npcs) {
                val nDx = npc.x - car.x
                val nDy = npc.y - car.y
                val nDist = sqrt(nDx * nDx + nDy * nDy)
                if (nDist < 95f) {
                    val dot = nDx * cos(car.angle) + nDy * sin(car.angle)
                    if (dot > 0f) {
                        obstacleAhead = true
                        break
                    }
                }
            }
        }
        
        if (obstacleAhead) {
            car.speed = (car.speed - 0.25f).coerceAtLeast(0f)
            car.honkCooldown -= dt
            if (car.honkCooldown <= 0f) {
                if (Random.nextFloat() < 0.4f) {
                    RetroSoundSynth.playCarHorn()
                    spawnFloatingText(car.x, car.y - 30f, "*BEEP! BEEP!* 🔊", Color(0xFFDFCC33))
                }
                car.honkCooldown = Random.nextFloat() * 4f + 3f
            }
            return
        }
        
        val isPanic = npcs.any { it.state == NPCState.FLEEING && sqrt((it.x - car.x) * (it.x - car.x) + (it.y - car.y) * (it.y - car.y)) < 300f }
        val targetCruiseSpeed = if (isPanic) 4.8f else 1.9f
        if (car.speed < targetCruiseSpeed) {
            car.speed = (car.speed + 0.12f).coerceAtMost(targetCruiseSpeed)
        } else if (car.speed > targetCruiseSpeed) {
            car.speed = (car.speed - 0.22f).coerceAtLeast(targetCruiseSpeed)
        }
        
        val cx = (car.x / TILE_SIZE).toInt()
        val cy = (car.y / TILE_SIZE).toInt()
        
        val checkAheadDist = 120f
        val aheadX = car.x + cos(car.angle) * checkAheadDist
        val aheadY = car.y + sin(car.angle) * checkAheadDist
        
        val isAheadSolid = isMovementSolid(aheadX, aheadY)
        val isAheadRoad = getTileAtPixel(aheadX, aheadY) == TileType.ROAD
        
        val isAtIntersection = getTileBase(cx, cy) == TileType.ROAD && 
                ((cy == 6 || cy == 14 || cy == 22 || cy == 27) && (cx == 7 || cx == 15 || cx == 23 || cx == 3 || cx == 27))
        
        var shouldTurn = isAheadSolid || !isAheadRoad
        if (isAtIntersection && car.speed > 0.5f && Random.nextFloat() < 0.08f) {
            shouldTurn = true
        }
        
        if (shouldTurn) {
            val currentAngle = car.angle
            val leftAngle = currentAngle - PI.toFloat() / 2f
            val rightAngle = currentAngle + PI.toFloat() / 2f
            
            val leftX = car.x + cos(leftAngle) * TILE_SIZE
            val leftY = car.y + sin(leftAngle) * TILE_SIZE
            val rightX = car.x + cos(rightAngle) * TILE_SIZE
            val rightY = car.y + sin(rightAngle) * TILE_SIZE
            
            val leftValid = getTileAtPixel(leftX, leftY) == TileType.ROAD && !isMovementSolid(leftX, leftY)
            val rightValid = getTileAtPixel(rightX, rightY) == TileType.ROAD && !isMovementSolid(rightX, rightY)
            
            val validAngles = mutableListOf<Float>()
            if (leftValid) validAngles.add(leftAngle)
            if (rightValid) validAngles.add(rightAngle)
            
            if (validAngles.isNotEmpty()) {
                car.angle = validAngles.random()
            } else {
                car.angle = currentAngle + PI.toFloat()
            }
        }
    }

    // PROJECTILE AND DAMAGE PROPAGATION
    private fun updateProjectiles(dt: Float) {
        val iterator = projectiles.listIterator()
        while (iterator.hasNext()) {
            val proj = iterator.next()

            val stepX = proj.vx * 700f * dt
            val stepY = proj.vy * 700f * dt
            proj.x += stepX
            proj.y += stepY
            proj.remainingRange -= sqrt(stepX * stepX + stepY * stepY)

            // Spawn tail smoke for Rockets
            if (proj.isRocket && Random.nextInt(100) < 60) {
                spawnParticle(proj.x, proj.y, -proj.vx * 1.5f, -proj.vy * 1.5f, Color.LightGray, 8f, 1f, 0.08f)
            }

            // Hit Map Walls checking
            if (isMovementSolid(proj.x, proj.y)) {
                if (proj.isRocket) triggerExplosionBlaster(proj.x, proj.y)
                iterator.remove()
                continue
            }

            // Check range expiry
            if (proj.remainingRange <= 0f) {
                if (proj.isRocket) triggerExplosionBlaster(proj.x, proj.y)
                iterator.remove()
                continue
            }

            // Check Player collision for NPC bullets
            if (!proj.isPlayerBullet) {
                val dx = player.x - proj.x
                val dy = player.y - proj.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 40f && !player.isDriving) {
                    takePlayerDamage(proj.damage, "Gunned down by Liberty Syndicate!")
                    iterator.remove()
                    continue
                }
            }

            // Check NPC collisions for Player bullets
            if (proj.isPlayerBullet) {
                var hit = false
                for (npc in npcs) {
                    val dx = npc.x - proj.x
                    val dy = npc.y - proj.y
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist < 40f) {
                        npc.health -= proj.damage
                        npc.state = NPCState.FLEEING
                        if (npc.type == NPCType.GANGSTER) {
                            npc.isHostile = true
                        }
                        
                        // Blood spurts
                        for (i in 0..2) {
                            spawnParticle(proj.x, proj.y, -proj.vx * 1.2f, -proj.vy * 1.2f, Color.Red, 5f, 0.8f, 0.05f)
                        }

                        // Trigger wanted level star rating
                        if (wantedStars == 0 && npc.type != NPCType.GANGSTER) {
                            wantedStars = 1
                        }

                        hit = true
                        break
                    }
                }

                if (hit) {
                    if (proj.isRocket) triggerExplosionBlaster(proj.x, proj.y)
                    iterator.remove()
                    continue
                }

                // Check Vehicles collision
                var hitCarIdx = -1
                for (i in vehicles.indices) {
                    val car = vehicles[i]
                    val dx = car.x - proj.x
                    val dy = car.y - proj.y
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist < 55f) {
                        hitCarIdx = i
                        break
                    }
                }

                if (hitCarIdx != -1) {
                    val car = vehicles[hitCarIdx]
                    car.health = (car.health - proj.damage).coerceAtLeast(0f)
                    
                    // Metal sparks
                    for (i in 0..3) {
                        spawnParticle(proj.x, proj.y, -proj.vx * 1.5f, -proj.vy * 1.5f, Color.Yellow, 4f, 0.6f, 0.07f)
                    }

                    if (proj.isRocket) {
                        triggerExplosionBlaster(proj.x, proj.y)
                    }
                    iterator.remove()
                    continue
                }

                // Check boss Helicopter collision in final mission
                if (heliSpawned && currentMissionStep == MissionStep.FINAL_DESTROY_HELI) {
                    val hdx = heliX - proj.x
                    val hdy = heliY - proj.y
                    val hdist = sqrt(hdx * hdx + hdy * hdy)
                    if (hdist < 90f) {
                        heliHealth = (heliHealth - proj.damage * 0.5f).coerceAtLeast(0f)
                        spawnFloatingText(heliX, heliY - 50f, "-HIT", Color.Yellow)
                        for (i in 0..5) {
                            spawnParticle(proj.x, proj.y, Random.nextFloat() * 3f - 1.5f, Random.nextFloat() * 3f - 1.5f, Color.White, 7f, 0.7f, 0.06f)
                        }
                        if (proj.isRocket) {
                            triggerExplosionBlaster(proj.x, proj.y)
                        }
                        iterator.remove()
                        continue
                    }
                }
            }
        }
    }

    // EXPLOSION MECHANICS (BLAST DAMAGE SPREAD)
    private fun triggerExplosionBlaster(ex: Float, ey: Float) {
        RetroSoundSynth.playExplosion()
        shakeDuration = 0.45f

        // Spawn beautiful big fireball particles
        for (i in 0..15) {
            val vx = Random.nextFloat() * 8f - 4f
            val vy = Random.nextFloat() * 8f - 4f
            val orangeFlames = Color(0xFFFF4500)
            spawnParticle(ex, ey, vx, vy, orangeFlames, 22f, 1.2f, 0.05f, isExp = true)
        }

        // Damage checking nearby NPCs / Vehicles
        val blastRadius = 150f
        for (npc in npcs) {
            val dx = npc.x - ex
            val dy = npc.y - ey
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < blastRadius) {
                npc.health -= (120f * (1f - dist / blastRadius)).toInt()
            }
        }

        for (car in vehicles) {
            val dx = car.x - ex
            val dy = car.y - ey
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < blastRadius) {
                car.health = (car.health - (150f * (1f - dist / blastRadius))).coerceAtLeast(0f)
            }
        }

        // Blow player if caught in blast
        val pdx = player.x - ex
        val pdy = player.y - ey
        val pdist = sqrt(pdx * pdx + pdy * pdy)
        if (pdist < blastRadius) {
            val baseDamage = (100f * (1f - pdist / blastRadius)).toInt()
            takePlayerDamage(baseDamage, "Caught in fiery RPG Blast!")
        }
    }

    private fun explodeVehicle(car: Vehicle) {
        triggerExplosionBlaster(car.x, car.y)
        // Spawn scorched wreck (will fade away or remain as flat visual)
        val metalWreck = Color(0xFF1C1D1F)
        for (i in 1..4) {
            spawnParticle(car.x, car.y, Random.nextFloat() * 1.5f - 0.75f, Random.nextFloat() * 1.5f - 0.75f, metalWreck, 18f, 2.0f, 0.01f)
        }
    }

    // PARTICLE ENGINE TICK
    private fun updateParticles(dt: Float) {
        particles.forEach { part ->
            part.x += part.vx * 60f * dt
            part.y += part.vy * 60f * dt
            part.life -= part.decay * 35f * dt
            if (part.life <= 0f) {
                particles.remove(part)
            }
        }

        // Update floating combat/cash text life
        val txtIterator = floatingTexts.listIterator()
        while (txtIterator.hasNext()) {
            val txt = txtIterator.next()
            txt.y -= 1.5f // Float float upwards
            txt.life -= 0.02f
            if (txt.life <= 0f) {
                txtIterator.remove()
            }
        }
    }

    // PICKUPS RECOVERY MECHANICS
    private fun updatePickups() {
        val iterator = pickups.listIterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            if (!p.active) {
                iterator.remove()
                continue
            }

            // Pickup distance
            val dx = player.x - p.x
            val dy = player.y - p.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < 45f) {
                // Apply pickup effects!
                when (p.type) {
                    PickupType.HEALTH -> {
                        if (player.health < 100) {
                            player.health = (player.health + 40).coerceAtMost(100)
                            spawnFloatingText(p.x, p.y, "+40 HEALTH ❤️", Color.Red)
                            p.active = false
                            RetroSoundSynth.playJingle()
                        }
                    }
                    PickupType.ARMOR -> {
                        if (player.armor < 100) {
                            player.armor = (player.armor + 50).coerceAtMost(100)
                            spawnFloatingText(p.x, p.y, "+50 ARMOR 🛡️", Color(0xFF00BFFF))
                            p.active = false
                            RetroSoundSynth.playJingle()
                        }
                    }
                    PickupType.WEAPON_PISTOL -> {
                        addWeaponToInventory(WeaponType.PISTOL, p.amountOrWeapon)
                        spawnFloatingText(p.x, p.y, "+PISTOL UNLOCKED!", Color.Yellow)
                        p.active = false
                        RetroSoundSynth.playJingle()
                    }
                    PickupType.WEAPON_SMG -> {
                        addWeaponToInventory(WeaponType.SMG, p.amountOrWeapon)
                        spawnFloatingText(p.x, p.y, "+UZI UNLOCKED!", Color.Green)
                        p.active = false
                        RetroSoundSynth.playJingle()
                    }
                    PickupType.WEAPON_SHOTGUN -> {
                        addWeaponToInventory(WeaponType.SHOTGUN, p.amountOrWeapon)
                        spawnFloatingText(p.x, p.y, "+SHOTGUN UNLOCKED!", Color.Magenta)
                        p.active = false
                        RetroSoundSynth.playJingle()
                    }
                    PickupType.WEAPON_RPG -> {
                        addWeaponToInventory(WeaponType.RPG, p.amountOrWeapon)
                        spawnFloatingText(p.x, p.y, "+ROCKETS UNLOCKED!", Color.Cyan)
                        p.active = false
                        RetroSoundSynth.playJingle()
                    }
                    PickupType.MONEY -> {
                        scoreCash += p.amountOrWeapon
                        spawnFloatingText(p.x, p.y, "+$$" + p.amountOrWeapon, Color.Green)
                        p.active = false
                        RetroSoundSynth.playShoot()
                    }
                }
            }
        }
    }

    private fun addWeaponToInventory(weapon: WeaponType, ammo: Int) {
        val currentAmmo = player.weaponsInventory[weapon] ?: 0
        if (currentAmmo == -1) {
            // Infinite
            return
        }
        player.weaponsInventory[weapon] = currentAmmo + ammo
        // Auto equip if fits
        if (player.activeWeapon == WeaponType.FISTS) {
            player.activeWeapon = weapon
        }
    }

    // WEAPON FIRE TRIGGERING (RANGED VELOCITIES)
    private fun triggerWeaponShoot() {
        val weapon = player.activeWeapon
        val currentAmmo = player.weaponsInventory[weapon] ?: 0

        if (currentAmmo == 0) {
            // Out of ammo! Beep hollowly and swap to fists
            player.activeWeapon = WeaponType.FISTS
            spawnFloatingText(player.x, player.y - 30f, "OUT OF AMMO", Color.LightGray)
            return
        }

        // Tick off ammo count (unless FISTS)
        if (weapon != WeaponType.FISTS) {
            player.weaponsInventory[weapon] = currentAmmo - 1
        }

        // Weapon firing behaviors
        fireCooldownRemaining = weapon.fireCooldown

        val barrelX = player.x + cos(player.angle) * 40f
        val barrelY = player.y + sin(player.angle) * 40f

        when (weapon) {
            WeaponType.FISTS -> {
                // Short-range punch collision checking
                RetroSoundSynth.playSuppressed()
                var punchedNpc: NPC? = null
                for (npc in npcs) {
                    val dx = npc.x - barrelX
                    val dy = npc.y - barrelY
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist < 40f) {
                        punchedNpc = npc
                        break
                    }
                }
                if (punchedNpc != null) {
                    punchedNpc.health -= weapon.damage
                    punchedNpc.state = NPCState.FLEEING
                    spawnParticle(barrelX, barrelY, cos(player.angle) * 1.5f, sin(player.angle) * 1.5f, Color.White, 8f, 0.4f, 0.1f)
                    spawnFloatingText(punchedNpc.x, punchedNpc.y, "WHACK", Color.White)
                    
                    if (wantedStars == 0 && punchedNpc.type != NPCType.GANGSTER) {
                        wantedStars = 1
                    }
                }
            }
            WeaponType.PISTOL -> {
                RetroSoundSynth.playShoot()
                projectiles.add(
                    Projectile(barrelX, barrelY, cos(player.angle), sin(player.angle), true, weapon.damage, false, weapon.range)
                )
                spawnMuzzleFlash(barrelX, barrelY)
            }
            WeaponType.SMG -> {
                RetroSoundSynth.playShoot()
                // Sprays with a bit of angular jitter noise!
                val spread = (Random.nextFloat() * 0.16f - 0.08f)
                projectiles.add(
                    Projectile(barrelX, barrelY, cos(player.angle + spread), sin(player.angle + spread), true, weapon.damage, false, weapon.range)
                )
                spawnMuzzleFlash(barrelX, barrelY)
            }
            WeaponType.SHOTGUN -> {
                RetroSoundSynth.playExplosion() // Loud boom!
                // Spray five pellets outwards
                val spreads = listOf(-0.15f, -0.07f, 0f, 0.07f, 0.15f)
                spreads.forEach { sprAngle ->
                    projectiles.add(
                        Projectile(barrelX, barrelY, cos(player.angle + sprAngle), sin(player.angle + sprAngle), true, weapon.damage, false, weapon.range)
                    )
                }
                spawnMuzzleFlash(barrelX, barrelY)
            }
            WeaponType.RPG -> {
                RetroSoundSynth.playExplosion()
                projectiles.add(
                    Projectile(barrelX, barrelY, cos(player.angle), sin(player.angle), true, weapon.damage, true, weapon.range)
                )
                spawnMuzzleFlash(barrelX, barrelY)
            }
        }
    }

    private fun shootNPCBullet(npc: NPC, weapon: WeaponType) {
        val barrelX = npc.x + cos(npc.angle) * 35f
        val barrelY = npc.y + sin(npc.angle) * 35f
        RetroSoundSynth.playShoot()
        projectiles.add(
            Projectile(barrelX, barrelY, cos(npc.angle), sin(npc.angle), false, weapon.damage, false, weapon.range)
        )
    }

    private fun spawnMuzzleFlash(bx: Float, by: Float) {
        for (i in 0..4) {
            val ang = player.angle + (Random.nextFloat() * 0.5f - 0.25f)
            val spd = Random.nextFloat() * 3f + 1f
            spawnParticle(bx, by, cos(ang) * spd, sin(ang) * spd, Color.Yellow, 6f, 0.6f, 0.09f)
        }
    }

    // TRAFFIC/PLAYER SKID MARKS INTEGRATOR
    private fun addSkidMark(cx: Float, cy: Float, carAngle: Float) {
        // Parallel tire tracks offset
        val offsetX = sin(carAngle) * 15f
        val offsetY = -cos(carAngle) * 15f
        skidMarks.add(SkidMark(cx - offsetX, cy - offsetY, cx + cos(carAngle) * 12f - offsetX, cy + sin(carAngle) * 12f - offsetY))
        skidMarks.add(SkidMark(cx + offsetX, cy + offsetY, cx + cos(carAngle) * 12f + offsetX, cy + sin(carAngle) * 12f + offsetY))
        if (skidMarks.size > 200) {
            skidMarks.removeAt(0)
            skidMarks.removeAt(0)
        }
    }

    // VEHICLE HIJACK / ENTER/EXIT ACTION
    fun toggleVehicleEnterExit() {
        if (player.isDriving) {
            // Eject player from car
            val carIdx = player.drivingVehicleIndex
            if (carIdx in vehicles.indices) {
                val car = vehicles[carIdx]
                car.containsPlayer = false
                car.speed = 0f
                
                // Position player slightly off to the side of the door
                val exitOffsetAngle = car.angle + PI.toFloat() / 2f
                player.x = car.x + cos(exitOffsetAngle) * 55f
                player.y = car.y + sin(exitOffsetAngle) * 55f
                player.isDriving = false
                player.drivingVehicleIndex = -1
                
                spawnFloatingText(player.x, player.y - 30f, "EJECT VEHICLE 🚪", Color.White)
                RetroSoundSynth.playCarHorn()
            }
        } else {
            // Find closest car to Jack!
            var closestIdx = -1
            var minDist = 90f // Stealing radius
            for (i in vehicles.indices) {
                val car = vehicles[i]
                val dx = player.x - car.x
                val dy = player.y - car.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < minDist) {
                    minDist = dist
                    closestIdx = i
                }
            }

            if (closestIdx != -1) {
                val car = vehicles[closestIdx]
                val hadAIdriver = car.hasDriverNpc
                
                car.containsPlayer = true
                player.isDriving = true
                player.drivingVehicleIndex = closestIdx
                player.x = car.x
                player.y = car.y
                
                if (hadAIdriver) {
                    car.hasDriverNpc = false
                    car.isTraffic = false
                    
                    // Spawn an ejected driver NPC nearby
                    val exitAngle = car.angle + PI.toFloat() / 2f
                    val ex = car.x + cos(exitAngle) * 60f
                    val ey = car.y + sin(exitAngle) * 60f
                    val ejectedCiv = NPC(
                        type = NPCType.PEDESTRIAN,
                        x = ex,
                        y = ey,
                        state = NPCState.FLEEING,
                        angle = exitAngle,
                        speed = 3.8f
                    )
                    ejectedCiv.panicTimer = 10f
                    ejectedCiv.activityText = "HIJACK PANIC"
                    ejectedCiv.activityEmoji = "😱"
                    npcs.add(ejectedCiv)
                    
                    // Give some stolen cash
                    val stolenCash = Random.nextInt(40, 150)
                    scoreCash += stolenCash
                    spawnFloatingText(car.x, car.y - 45f, "HIJACKED TRAXI! +$$stolenCash 💰", Color.Yellow)
                    
                    if (wantedStars == 0) {
                        wantedStars = 1
                    }
                } else {
                    spawnFloatingText(car.x, car.y - 45f, "VEHICLE HIJACKED! 🚗", Color.Yellow)
                }
                RetroSoundSynth.playCarHorn()
            } else {
                spawnFloatingText(player.x, player.y - 30f, "NO VEHICLES NEARBY", Color.LightGray)
            }
        }
    }

    // AMMU-NATION BUYING AND RE-SPRAY TRIGGERING
    fun buyWeaponFromAmmu(type: WeaponType) {
        if (scoreCash >= type.cost) {
            scoreCash -= type.cost
            addWeaponToInventory(type, type.ammoCapacity)
            RetroSoundSynth.playJingle()
            spawnFloatingText(player.x, player.y, "PURCHASED " + type.displayName, Color.Green)
        } else {
            spawnFloatingText(player.x, player.y, "NOT ENOUGH CASH!", Color.Red)
            RetroSoundSynth.playBustedAlarm()
        }
    }

    fun visitPayNSpray() {
        if (wantedStars > 0) {
            val cost = 1000
            if (scoreCash >= cost) {
                scoreCash -= cost
                wantedStars = 0
                wantedCooldownTimer = 0f
                RetroSoundSynth.playJingle()
                spawnFloatingText(player.x, player.y - 45f, "CAR SPRAYED! WANTED CLEARED! 🎨", Color.Yellow)
                
                // Emit colorful paint spray particles
                val colorsList = listOf(Color.Cyan, Color.Magenta, Color.Yellow, Color.Green)
                for (i in 0..25) {
                    spawnParticle(player.x, player.y, Random.nextFloat() * 6f - 3f, Random.nextFloat() * 6f - 3f, colorsList.random(), 8f, 1f, 0.04f)
                }
            } else {
                spawnFloatingText(player.x, player.y - 30f, "NEED $1000 FOR RE-SPRAY!", Color.Red)
            }
        } else {
            spawnFloatingText(player.x, player.y - 30f, "CAR IS ALREADY CLEAN", Color.LightGray)
        }
    }

    // DAMAGE HARBINGER
    fun takePlayerDamage(amount: Int, reason: String) {
        val finalDmg = if (player.armor > 0) {
            val armorDmg = (amount * 0.65f).toInt()
            player.armor = (player.armor - armorDmg).coerceAtLeast(0)
            (amount * 0.35f).toInt()
        } else amount

        player.health = (player.health - finalDmg).coerceAtLeast(0)
        spawnFloatingText(player.x, player.y - 20f, "-$amount HP 💥", Color.Red)
        shakeDuration = 0.2f

        if (player.health <= 0) {
            triggerWasted()
        }
    }

    private fun triggerWasted() {
        isWasted = true
        activeTargetX = -1f
        activeTargetY = -1f
        RetroSoundSynth.playExplosion()
        RetroSoundSynth.playBustedAlarm()

        // Empty current mission active checkpoint
        if (currentMissionId != MissionId.NONE) {
            currentMissionStep = MissionStep.NOT_STARTED
            currentMissionId = MissionId.NONE
        }
    }

    private fun arrestPlayer() {
        isBusted = true
        activeTargetX = -1f
        activeTargetY = -1f
        RetroSoundSynth.playBustedAlarm()

        if (currentMissionId != MissionId.NONE) {
            currentMissionStep = MissionStep.NOT_STARTED
            currentMissionId = MissionId.NONE
        }
    }

    fun respawnAtHospital() {
        isWasted = false
        player.health = 100
        player.armor = 0
        player.isDriving = false
        player.drivingVehicleIndex = -1
        wantedStars = 0
        // Lose hospital fee
        scoreCash = (scoreCash - 300).coerceAtLeast(0)

        // Hospital coordinates grid (20,10)
        player.x = 20 * TILE_SIZE + TILE_SIZE / 2f
        player.y = 10 * TILE_SIZE + TILE_SIZE / 2f
    }

    fun respawnAtPoliceStation() {
        isBusted = false
        player.health = 100
        player.armor = 0
        player.isDriving = false
        player.drivingVehicleIndex = -1
        wantedStars = 0
        // Lose bribe bribe fee and weapons!
        scoreCash = (scoreCash - 500).coerceAtLeast(0)
        
        // Remove weapons other than Fists
        player.weaponsInventory.clear()
        player.weaponsInventory[WeaponType.FISTS] = -1
        player.activeWeapon = WeaponType.FISTS

        // Police Station grid (10,10)
        player.x = 10 * TILE_SIZE + TILE_SIZE / 2f
        player.y = 10 * TILE_SIZE + TILE_SIZE / 2f
    }

    // MISSION STATE HANDLER LOGIC
    fun selectMission(m: MissionId) {
        showBriefScreen = m
    }

    fun startMission(m: MissionId) {
        showBriefScreen = null
        currentMissionId = m
        secondTimerAccumulator = 0f

        when (m) {
            MissionId.NONE -> {
                currentMissionStep = MissionStep.NOT_STARTED
                activeTargetX = -1f
                activeTargetY = -1f
            }
            MissionId.LUIGI_GIRLS -> {
                currentMissionStep = MissionStep.LUIGI_GET_CAR
                missionTimer = 90
                missionStatusText = "STOLEN CAR NEEDED: Find a valid Sedan and hijack it!"
                
                // Point arrow blip on map to nearest Sedan
                setCheckpointToClosestVeh(VehicleType.SEDAN)
            }
            MissionId.PUMP_ACTION -> {
                currentMissionStep = MissionStep.PUMP_GET_SHOTGUN
                missionTimer = 0
                missionStatusText = "NORTH ALLEY SUPPLY: Snatch the hidden Shotgun in the north alley!"
                
                // Hidden Weapon Box at (4500, 900)
                activeTargetX = 4500f
                activeTargetY = 900f
                activeTargetIcon = "📦"
                spawnPickup(PickupType.WEAPON_SHOTGUN, 4500f, 900f, 30)
            }
            MissionId.GETAWAY -> {
                currentMissionStep = MissionStep.LUIGI_GET_CAR
                missionStatusText = "GETAWAY VEHICLE: Jack a sedan to pick up the bank robbery crew!"
                setCheckpointToClosestVeh(VehicleType.SEDAN)
            }
            MissionId.DECOY -> {
                currentMissionStep = MissionStep.DECOY_SURVIVE
                missionTimer = 70
                missionStatusText = "MILITARY TANK INFILTRATION: Steal the Navy Tank parked at base grid (28, 5)!"
                
                activeTargetX = 28 * TILE_SIZE + 150f
                activeTargetY = 5 * TILE_SIZE + 150f
                activeTargetIcon = "🛡️"

                // Spawn military Rhino tank there
                spawnVehicle(VehicleType.TANK, activeTargetX, activeTargetY, 0f)
            }
            MissionId.FINAL_EXCHANGE -> {
                currentMissionStep = MissionStep.FINAL_KILL_GUARDS
                missionStatusText = "AMBUSH DOCKS: Drive to Portland docks (28, 28) and prepare for warfare!"
                activeTargetX = 28 * TILE_SIZE + 150f
                activeTargetY = 28 * TILE_SIZE + 150f
                activeTargetIcon = "⚔️"

                // Unlocks weapon crates to prepare
                addWeaponToInventory(WeaponType.RPG, 4)
            }
        }

        RetroSoundSynth.playJingle()
    }

    private fun updateMissionLogic(dt: Float) {
        if (currentMissionId == MissionId.NONE) return

        // Global second objective counter ticking down
        secondTimerAccumulator += dt
        if (secondTimerAccumulator >= 1f) {
            secondTimerAccumulator = 0f
            if (missionTimer > 0) {
                missionTimer--
                if (missionTimer <= 0) {
                    onMissionFailed("TIME RAN OUT!")
                }
            }
        }

        val px = player.x
        val py = player.y

        when (currentMissionId) {
            MissionId.NONE -> {}
            MissionId.LUIGI_GIRLS -> {
                if (currentMissionStep == MissionStep.LUIGI_GET_CAR) {
                    if (player.isDriving) {
                        val car = vehicles[player.drivingVehicleIndex]
                        if (car.type == VehicleType.SEDAN) {
                            currentMissionStep = MissionStep.LUIGI_PICK_MISTY
                            missionStatusText = "PICK UP MISTY: Cruise to Portland Clinic!"
                            
                            // Point Clinic cell (28, 25)
                            activeTargetX = 28 * TILE_SIZE + 150f
                            activeTargetY = 25 * TILE_SIZE + 150f
                            activeTargetIcon = "🎀"

                            // Spawn Misty contact npc there
                            npcs.add(NPC(NPCType.MISSION_CONTACT, activeTargetX, activeTargetY, health = 100, state = NPCState.WANDERING))
                        }
                    }
                } else if (currentMissionStep == MissionStep.LUIGI_PICK_MISTY) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 120f && player.isDriving) {
                        // Misty climbed inside car! Play horn
                        currentMissionStep = MissionStep.LUIGI_DROP_CLUB
                        missionStatusText = "DELIVER MISTY: Transport Misty quickly to Luigi's Club grid (6, 26)!"
                        RetroSoundSynth.playCarHorn()
                        
                        // Remove clinic contact, since she is inside the player's taxi!
                        npcs.removeAll { it.type == NPCType.MISSION_CONTACT }

                        // Luigi's Club checkpoint!
                        activeTargetX = 6 * TILE_SIZE + 150f
                        activeTargetY = 26 * TILE_SIZE + 150f
                        activeTargetIcon = "🎵"
                    }
                } else if (currentMissionStep == MissionStep.LUIGI_DROP_CLUB) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 100f && player.isDriving) {
                        onMissionSuccess(MissionId.LUIGI_GIRLS)
                    }
                }
            }

            MissionId.PUMP_ACTION -> {
                if (currentMissionStep == MissionStep.PUMP_GET_SHOTGUN) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 90f) {
                        currentMissionStep = MissionStep.PUMP_DESTROY_CAR
                        missionStatusText = "DESTROY PURPLE CAR: Shoot the rival gang's car on the highway!"
                        
                        // Spawn rival gang wagon roaming around
                        val wagon = spawnVehicle(VehicleType.SEDAN, 4500f, 4500f, 0f)
                        wagon.health = 100f

                        // Make them purple
                        activeTargetX = wagon.x
                        activeTargetY = wagon.y
                        activeTargetIcon = "👿"

                        // Spawn 2 armed rival gangsters inside
                        npcs.add(NPC(NPCType.GANGSTER, 4400f, 4500f, state = NPCState.CHASING, isHostile = true))
                        npcs.add(NPC(NPCType.GANGSTER, 4600f, 4500f, state = NPCState.CHASING, isHostile = true))
                    }
                } else if (currentMissionStep == MissionStep.PUMP_DESTROY_CAR) {
                    // Spot target wagon car and update checkpoint coords to track it!
                    val purpleCars = vehicles.filter { it.type == VehicleType.SEDAN && it.id != player.drivingVehicleIndex }
                    if (purpleCars.isNotEmpty()) {
                        val firstPurple = purpleCars[0]
                        activeTargetX = firstPurple.x
                        activeTargetY = firstPurple.y
                    } else {
                        // Wagon is destroyed!
                        onMissionSuccess(MissionId.PUMP_ACTION)
                    }
                }
            }

            MissionId.GETAWAY -> {
                if (currentMissionStep == MissionStep.LUIGI_GET_CAR) {
                    if (player.isDriving) {
                        val car = vehicles[player.drivingVehicleIndex]
                        if (car.type == VehicleType.SEDAN) {
                            currentMissionStep = MissionStep.GETAWAY_HEIST_WAIT
                            missionStatusText = "THE HEIST: Park outside Liberty Bank grid (23, 17) and pick up crew!"
                            
                            activeTargetX = 23 * TILE_SIZE + 150f
                            activeTargetY = 17 * TILE_SIZE + 150f
                            activeTargetIcon = "🏦"
                        }
                    }
                } else if (currentMissionStep == MissionStep.GETAWAY_HEIST_WAIT) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 120f && player.isDriving) {
                        // Heist triggers!
                        currentMissionStep = MissionStep.GETAWAY_ESC_SPRAY
                        missionStatusText = "DITCH COPS: Immediately drive to Pay 'n' Spray grid (25, 10) to reset 3-stars!"
                        RetroSoundSynth.playBustedAlarm()
                        
                        wantedStars = 3 // Intense cops chase!
                        activeTargetX = 25 * TILE_SIZE + 150f
                        activeTargetY = 10 * TILE_SIZE + 150f
                        activeTargetIcon = "🎨"
                    }
                } else if (currentMissionStep == MissionStep.GETAWAY_ESC_SPRAY) {
                    if (wantedStars == 0) {
                        currentMissionStep = MissionStep.GETAWAY_SAFEHOUSE
                        missionStatusText = "SAFEHOUSE DROP: Drive banks crew to Portland Safehouse (5, 5)!"
                        activeTargetX = 5 * TILE_SIZE + 150f
                        activeTargetY = 5 * TILE_SIZE + 150f
                        activeTargetIcon = "🏡"
                    }
                } else if (currentMissionStep == MissionStep.GETAWAY_SAFEHOUSE) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 120f && player.isDriving) {
                        onMissionSuccess(MissionId.GETAWAY)
                    }
                }
            }

            MissionId.DECOY -> {
                if (currentMissionStep == MissionStep.DECOY_SURVIVE) {
                    missionStatusText = "FBI ASSAULT: SURVIVE THE SWAT PURSUIT ($missionTimer s) IN THE NAVY TANK!"
                    wantedStars = 5 // Red Alert FBI SWAT Chase!

                    // Set target tracking to Safehouse Parking lot eventually
                    if (missionTimer <= 0) {
                        currentMissionStep = MissionStep.GETAWAY_SAFEHOUSE
                        missionStatusText = "STASH THE TANK: Escape pursuit and hide in garage parking (20, 20)!"
                        activeTargetX = 20 * TILE_SIZE + 150f
                        activeTargetY = 20 * TILE_SIZE + 150f
                        activeTargetIcon = "🏁"
                        wantedStars = 1
                    }
                } else if (currentMissionStep == MissionStep.GETAWAY_SAFEHOUSE) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 120f && player.isDriving) {
                        onMissionSuccess(MissionId.DECOY)
                    }
                }
            }

            MissionId.FINAL_EXCHANGE -> {
                if (currentMissionStep == MissionStep.FINAL_KILL_GUARDS) {
                    val dx = activeTargetX - px
                    val dy = activeTargetY - py
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < 150f) {
                        // Spawn Colombian Cartel ambush!
                        missionStatusText = "AMBUSH WARFARE: Defeat all 8 armed Cartel Gunmen at Portland Docks!"
                        activeTargetX = -1f
                        activeTargetY = -1f

                        for (i in 0..7) {
                            npcs.add(
                                NPC(
                                    NPCType.GANGSTER,
                                    px + Random.nextFloat() * 400f - 200f,
                                    py + Random.nextFloat() * 400f - 200f,
                                    state = NPCState.ATTACKING,
                                    isHostile = true,
                                    health = 100
                                )
                            )
                        }
                        currentMissionStep = MissionStep.FINAL_DESTROY_HELI
                    }
                } else if (currentMissionStep == MissionStep.FINAL_DESTROY_HELI) {
                    val activeThreats = npcs.count { it.type == NPCType.GANGSTER && it.health > 0 }
                    if (activeThreats <= 2) {
                        if (!heliSpawned) {
                            heliSpawned = true
                            heliHealth = 200f
                            heliX = px - 250f
                            heliY = py - 200f
                        }
                        missionStatusText = "TAKE DOWN CATALINA: Rocket-blast the bulletproof getaway helicopter hover-firing nearby!"
                        
                        // Slowly move boss helicopter hovering above player
                        val hdx = px - heliX
                        val hdy = py - heliY
                        val hd = sqrt(hdx * hdx + hdy * hdy)
                        if (hd > 50f) {
                            heliX += (hdx / hd) * 110f * dt
                            heliY += (hdy / hd) * 110f * dt
                        }

                        // Heli fires explosive bullets at player intermittently
                        if (Random.nextInt(100) < 2) {
                            RetroSoundSynth.playExplosion()
                            projectiles.add(
                                Projectile(heliX, heliY, hdx/hd, hdy/hd, false, 35, false, 800f)
                            )
                        }

                        activeTargetX = heliX
                        activeTargetY = heliY
                        activeTargetIcon = "🚁"

                        if (heliHealth <= 0f) {
                            // Epic Boss Helicopter Destroyed! Completes Game!
                            triggerExplosionBlaster(heliX, heliY)
                            gameCompleted = true
                            onMissionSuccess(MissionId.FINAL_EXCHANGE)
                        }
                    }
                }
            }
        }
    }

    private fun setCheckpointToClosestVeh(type: VehicleType) {
        val matching = vehicles.filter { it.type == type }
        if (matching.isNotEmpty()) {
            val closest = matching.minByOrNull { sqrt((it.x - player.x).pow(2) + (it.y - player.y).pow(2)) }
            closest?.let {
                activeTargetX = it.x
                activeTargetY = it.y
                activeTargetIcon = "🚗"
            }
        }
    }

    private fun onMissionSuccess(m: MissionId) {
        RetroSoundSynth.playJingle()
        scoreCash += m.reward
        spawnFloatingText(player.x, player.y - 60f, "MISSION ACCOMPLISHED! +$$" + m.reward, Color.Green)
        currentMissionId = MissionId.NONE
        currentMissionStep = MissionStep.COMPLETED
        missionTimer = 0
        wantedStars = 0
        activeTargetX = -1f
        activeTargetY = -1f
        heliSpawned = false
        npcs.removeAll { it.type == NPCType.MISSION_CONTACT }
    }

    private fun onMissionFailed(reason: String) {
        RetroSoundSynth.playBustedAlarm()
        spawnFloatingText(player.x, player.y - 60f, "MISSION FAILED: $reason", Color.Red)
        currentMissionId = MissionId.NONE
        currentMissionStep = MissionStep.NOT_STARTED
        wantedStars = 0
        activeTargetX = -1f
        activeTargetY = -1f
        heliSpawned = false
        npcs.removeAll { it.type == NPCType.MISSION_CONTACT }
    }

    // POLICE PURSUIT SPANNING DYNAMICS
    private fun handlePoliceSpawns(dt: Float) {
        if (wantedStars == 0) return

        copCarSpawnCooldown -= (dt * 1000).toLong()
        if (npcs.count { it.type == NPCType.POLICE } < (wantedStars * 2) && spawnNPCCooldown <= 0) {
            // Spawn patrol cops on foot near player's screen perimeter
            val spawnAngle = Random.nextFloat() * 2f * PI.toFloat()
            val sx = player.x + cos(spawnAngle) * 500f
            val sy = player.y + sin(spawnAngle) * 500f
            if (!isMovementSolid(sx, sy)) {
                npcs.add(
                    NPC(NPCType.POLICE, sx, sy, state = NPCState.CHASING, speed = 4.2f + wantedStars * 0.15f)
                )
            }
        }

        // Spawn police cruisers to chase / ram the player on higher wanted levels!
        if (wantedStars >= 2 && copCarSpawnCooldown <= 0L) {
            copCarSpawnCooldown = (8000L - wantedStars * 900L).coerceAtLeast(3000L)
            
            val spawnAngle = Random.nextFloat() * 2f * PI.toFloat()
            val sx = player.x + cos(spawnAngle) * 750f
            val sy = player.y + sin(spawnAngle) * 750f
            
            if (!isMovementSolid(sx, sy)) {
                val copCruiser = spawnVehicle(VehicleType.POLICE, sx, sy, spawnAngle - PI.toFloat())
                copCruiser.speed = 7.5f
                
                // Play Siren Alert blips
                RetroSoundSynth.playSiren(high = Random.nextBoolean())
                spawnFloatingText(player.x - 20f, player.y - 60f, "COPS COV! 🚨", Color.Blue)
            }
        }

        // Update active police sirens animation and sirens beep
        if (Random.nextInt(100) < 5) {
            RetroSoundSynth.playSiren(high = Random.nextBoolean())
        }

        // Move active AI police cruisers toward player if chasing
        vehicles.forEach { car ->
            if (car.type == VehicleType.POLICE && !car.containsPlayer) {
                // Seek player
                val cdx = player.x - car.x
                val cdy = player.y - car.y
                val dist = sqrt(cdx * cdx + cdy * cdy)
                if (dist > 50f) {
                    car.angle = atan2(cdy, cdx)
                    car.speed = 6.2f + wantedStars * 0.3f
                } else {
                    // Ram player!
                    car.speed = 1f
                    if (Random.nextInt(100) < 10) {
                        explodeVehicle(car)
                        vehicles.remove(car)
                    }
                }
            }
        }
    }

    // TRAFFIC REPOPULATOR
    private fun repopulateNPCs(force: Boolean) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - spawnNPCCooldown < 2000 && !force) return
        spawnNPCCooldown = currentTime

        val maxCivs = 18
        if (npcs.count { it.type == NPCType.PEDESTRIAN } < maxCivs) {
            // Spawn random pedestrians along roads or sidewalks
            val rx = player.x + Random.nextFloat() * 1400f - 700f
            val ry = player.y + Random.nextFloat() * 1400f - 700f
            val tile = getTileAtPixel(rx, ry)
            if ((tile == TileType.SIDEWALK || tile == TileType.ROAD) && !isMovementSolid(rx, ry)) {
                // Initialize pedestrian routines
                val hours = systemTimeHours
                val p = NPC(NPCType.PEDESTRIAN, rx, ry, angle = Random.nextFloat() * 2 * PI.toFloat(), state = NPCState.WANDERING)
                assignNPCDailyRoutine(p, hours)
                npcs.add(p)
            }
        }

        // Spawn random gangster territories
        val maxGangs = 10
        if (npcs.count { it.type == NPCType.GANGSTER } < maxGangs) {
            val rx = player.x + Random.nextFloat() * 1500f - 750f
            val ry = player.y + Random.nextFloat() * 1500f - 750f
            val tile = getTileAtPixel(rx, ry)
            if (tile == TileType.SIDEWALK && !isMovementSolid(rx, ry)) {
                val g = NPC(NPCType.GANGSTER, rx, ry, angle = Random.nextFloat() * 2 * PI.toFloat(), state = NPCState.WANDERING, health = 100)
                g.activityText = "Gang Patrol"
                g.activityEmoji = "👿"
                npcs.add(g)
            }
        }

        // --- NEW IMMERSIVE DYNAMIC AI TRAFFIC CARS ON ROADS ---
        val maxTraffic = 6
        val currentTrafficCount = vehicles.count { it.isTraffic && it.health > 0f }
        if (currentTrafficCount < maxTraffic) {
            val rx = player.x + Random.nextFloat() * 1600f - 800f
            val ry = player.y + Random.nextFloat() * 1600f - 800f
            val distToPlayer = sqrt((rx - player.x) * (rx - player.x) + (ry - player.y) * (ry - player.y))
            
            // Limit spawning distance to look natural
            if (distToPlayer in 380f..950f) {
                val cx = (rx / TILE_SIZE).toInt().coerceIn(0, MAP_GRID_SIZE - 1)
                val cy = (ry / TILE_SIZE).toInt().coerceIn(0, MAP_GRID_SIZE - 1)
                if (getTileBase(cx, cy) == TileType.ROAD && !isMovementSolid(rx, ry)) {
                    val roadX = cx * TILE_SIZE + TILE_SIZE / 2f
                    val roadY = cy * TILE_SIZE + TILE_SIZE / 2f
                    
                    // Determine road direction
                    val isHorizontal = (cy == 6 || cy == 14 || cy == 22 || cy == 3 || cy == 27)
                    val spawnAngle = if (isHorizontal) {
                        if (Random.nextBoolean()) 0f else PI.toFloat()
                    } else {
                        if (Random.nextBoolean()) PI.toFloat() / 2f else -PI.toFloat() / 2f
                    }
                    
                    val vehicleTypes = listOf(VehicleType.SEDAN, VehicleType.SPORTS, VehicleType.BIKE)
                    val chosenType = vehicleTypes.random()
                    
                    val trafficCar = spawnVehicle(chosenType, roadX, roadY, spawnAngle)
                    trafficCar.isTraffic = true
                    trafficCar.hasDriverNpc = true
                    trafficCar.speed = 1.8f
                }
            }
        }
    }
}
