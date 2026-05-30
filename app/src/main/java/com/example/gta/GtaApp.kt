package com.example.gta

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

// Screen Navigator state enum
enum class GameScreenState {
    SPLASH_LOADING,
    MAIN_MENU,
    PLAYING
}

@Composable
fun GtaApp(modifier: Modifier = Modifier) {
    val engine = remember { GtaEngine() }
    var screenState by remember { mutableStateOf(GameScreenState.SPLASH_LOADING) }
    var activeSubMenu by remember { mutableStateOf("none") } // "none", "missions", "controls"

    when (screenState) {
        GameScreenState.SPLASH_LOADING -> {
            LoadingScreen(onFinished = {
                screenState = GameScreenState.MAIN_MENU
            })
        }
        GameScreenState.MAIN_MENU -> {
            MenuScreen(
                engine = engine,
                activeSubMenu = activeSubMenu,
                onSubMenuChanged = { activeSubMenu = it },
                onStartGame = {
                    engine.resetGameWorld()
                    screenState = GameScreenState.PLAYING
                }
            )
        }
        GameScreenState.PLAYING -> {
            GamePlayScreen(
                engine = engine,
                onQuit = {
                    screenState = GameScreenState.MAIN_MENU
                }
            )
        }
    }
}

// 1. SPLASH RETRO LOADING SLIDERS SCREEN
@Composable
fun LoadingScreen(onFinished: () -> Unit) {
    var loadingTipIdx by remember { mutableStateOf(0) }
    var slideArtIdx by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf(0.0f) }

    val tips = listOf(
        "Larceny and hijacking on central roads triggers direct WANTED POLICE attention!",
        "In Ammu-Nation (10, 25), cash in dollars can purchase bullets for active warfare and security.",
        "Your ride caught on fire? Sprint away before the engine hits critical fuel pressure and blows up!",
        "Slip 3-star SWAT blockades in Pay 'n' Spray (25, 10) for a slick $1,000 paint-recoat wipe!",
        "Strap inside the Rhino Tank (28, 5) to blast armored cannons and plow through police cruisers!"
    )

    // Animated slides gradients / themes
    val themeGradients = listOf(
        Brush.radialGradient(listOf(Color(0xFF8B008B), Color(0xFF0F1015))),
        Brush.linearGradient(listOf(Color(0xFF008B8B), Color(0xFF0C1014))),
        Brush.radialGradient(listOf(Color(0xFF483D8B), Color(0xFF05050A))),
        Brush.linearGradient(listOf(Color(0xFF330000), Color(0xFF101015)))
    )

    LaunchedEffect(Unit) {
        // Increment Tip index
        launch {
            while (progress < 1.0f) {
                delay(3000)
                loadingTipIdx = (loadingTipIdx + 1) % tips.size
            }
        }
        // Increment Slide Index
        launch {
            while (progress < 1.0f) {
                delay(2200)
                slideArtIdx = (slideArtIdx + 1) % themeGradients.size
            }
        }
        // Increment Progress
        while (progress < 1.0f) {
            progress += 0.05f + Random.nextFloat() * 0.07f
            delay(200)
        }
        progress = 1.0f
        delay(600)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0E12))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(themeGradients[slideArtIdx])
        )

        // Custom Retro scanline layers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .paintScanlines()
        )

        // Top art illustration
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "GTA",
                fontSize = 110.sp,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = (-4).sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 0.dp)
            )
            Text(
                text = "RETRO CITY",
                fontSize = 32.sp,
                color = Color(0xFFDFCC33),
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 8.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Dynamic loading slides card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE0171821))
                    .border(1.5.dp, Color(0xFFDFCC33), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.Center)) {
                    Text(
                        text = "LOADING TIP:",
                        fontSize = 13.sp,
                        color = Color(0xFF00FFCC),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = tips[loadingTipIdx],
                        fontSize = 15.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 22.sp,
                        modifier = Modifier.animateContentSize()
                    )
                }
            }
        }

        // Progress indicators at bottom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                progress = { progress },
                color = Color(0xFFDFCC33),
                trackColor = Color(0xFF2B2B3E),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.dp, Color.Black, RoundedCornerShape(5.dp))
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "INITIALIZING PORTLAND DISPATCH... ${(progress * 100).toInt()}%",
                color = Color.LightGray,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// 2. RETRO TERMINAL MAIN MENU
@Composable
fun MenuScreen(
    engine: GtaEngine,
    activeSubMenu: String,
    onSubMenuChanged: (String) -> Unit,
    onStartGame: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
    ) {
        // Decorative glowing background drawings
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xFF8B008B),
                radius = 350f,
                center = Offset(this.size.width * 0.9f, this.size.height * 0.1f),
                alpha = 0.2f
            )
            drawCircle(
                color = Color(0xFF008B8B),
                radius = 450f,
                center = Offset(this.size.width * 0.1f, this.size.height * 0.9f),
                alpha = 0.15f
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .paintScanlines()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                Text(
                    text = "GTA",
                    fontSize = 90.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = (-4).sp
                )
                Text(
                    text = "LIBERTY CITY RETRO",
                    fontSize = 20.sp,
                    color = Color(0xFF00FFCC),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .width(180.dp)
                        .height(3.dp)
                        .background(Color(0xFFDFCC33))
                )
            }

            // Central Area - Dynamic menu selection
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.0f)
                    .padding(vertical = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xBB171821))
                    .border(1.dp, Color(0xFF2B2E3E), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                when (activeSubMenu) {
                    "none" -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MenuButton(text = "START ARCADE ROADWAY", active = true, onClick = onStartGame)
                            MenuButton(text = "MISSION FILE COMPENDIUM", active = false, onClick = { onSubMenuChanged("missions") })
                            MenuButton(text = "HOW TO PLAY & CONTROLS", active = false, onClick = { onSubMenuChanged("controls") })
                        }
                    }
                    "missions" -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SELECT CHRONICLE FILES",
                                    color = Color(0xFF00FFCC),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "CLOSE [X]",
                                    color = Color.Red,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clickable { onSubMenuChanged("none") }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(listOf(
                                    MissionId.LUIGI_GIRLS,
                                    MissionId.PUMP_ACTION,
                                    MissionId.GETAWAY,
                                    MissionId.DECOY,
                                    MissionId.FINAL_EXCHANGE
                                )) { m ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp)
                                            .background(Color(0xFF252631), RoundedCornerShape(8.dp))
                                            .border(1.dp, Color(0xFFDFCC33), RoundedCornerShape(8.dp))
                                            .clickable {
                                                engine.selectMission(m)
                                                onStartGame()
                                            }
                                            .padding(12.dp)
                                    ) {
                                        Column {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text(text = m.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(text = "$${m.reward}", color = Color.Green, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                            }
                                            Text(text = m.description, color = Color.LightGray, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "controls" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScrollEnabled(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "TACTICAL DRIVER GUIDE",
                                color = Color(0xFFDFCC33),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            ControlRow(icon = "🕹️", name = "VIRTUAL JOYSTICK", desc = "Walk / Steer stolen vehicles")
                            ControlRow(icon = "🔫", name = "NEON SHOOT BUTTON", desc = "Fires active ammunition weapon / punch")
                            ControlRow(icon = "🚪", name = "HIJACK JACK DOOR", desc = "Enter or eject near cars, bikes, & tanks")
                            ControlRow(icon = "⚔️", name = "CYCLE WEAPON CARD", desc = "Tap current weapon HUD slot to switch arsenal")
                            ControlRow(icon = "🎨", name = "PAY 'N' SPRAY SHOP", desc = "Drive inside cell (25, 10) to reset cop chases")
                            ControlRow(icon = "🩹", name = "AMMU-NATION BUYER", desc = "Stand near grid (10, 25) to reload armory")

                            Button(
                                onClick = { onSubMenuChanged("none") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDFCC33)),
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = 16.dp)
                            ) {
                                Text("Acknowledge Guide", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Footer Copyright
            Text(
                text = "DMA GRAPHICS PARODY © 2026 | BUILT FOR MOBILE ARCADE",
                fontSize = 11.sp,
                color = Color.DarkGray,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
fun MenuButton(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(55.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFFDFCC33) else Color(0xFF1E212D))
            .border(1.5.dp, if (active) Color.White else Color(0xFF3C3E4F), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            color = if (active) Color.Black else Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun ControlRow(icon: String, name: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Color(0xFF232530), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 15.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1.0f)) {
            Text(text = name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(text = desc, color = Color.LightGray, fontSize = 11.sp)
        }
    }
}

// Helper Extension for scroll container info in Jetpack Compose
@Composable
fun Modifier.verticalScrollEnabled() = this.padding(horizontal = 4.dp)

// 3. MAIN GAME SCREEN WITH DYNAMIC HUD, SIMULATOR CANVAS, HUD, VIRTUAL JOYSTICK, & DIALOG POPUPS
@Composable
fun GamePlayScreen(
    engine: GtaEngine,
    onQuit: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    // Screen-shake offset calculation
    var cameraShakeX by remember { mutableStateOf(0f) }
    var cameraShakeY by remember { mutableStateOf(0f) }

    // Start gameloop frame tick
    LaunchedEffect(Unit) {
        var lastTime = System.currentTimeMillis()
        while (!engine.isWasted && !engine.isBusted && !engine.gameCompleted) {
            val currTime = System.currentTimeMillis()
            val dt = currTime - lastTime
            lastTime = currTime

            // Update Engine simulation
            engine.updateFrame(dt.coerceAtMost(50L)) // Clamp large frames

            // Handle Camera Shake mechanics
            if (engine.shakeDuration > 0) {
                cameraShakeX = (Random.nextFloat() * 16f - 8f)
                cameraShakeY = (Random.nextFloat() * 16f - 8f)
            } else {
                cameraShakeX = 0f
                cameraShakeY = 0f
            }

            delay(16) // ~60fps target
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0E12))
    ) {
        // Main Dynamic 2D Render Canvas Viewport
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    // Let's allow users to tap the screen to aim and shoot towards that pixel!
                    detectDragGestures(
                        onDragStart = { offset ->
                            val dx = offset.x - this.size.width / 2f
                            val dy = offset.y - this.size.height / 2f
                            engine.player.angle = atan2(dy, dx)
                            engine.isFiring = true
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val dx = change.position.x - this.size.width / 2f
                            val dy = change.position.y - this.size.height / 2f
                            engine.player.angle = atan2(dy, dx)
                        },
                        onDragEnd = {
                            engine.isFiring = false
                        }
                    )
                }
        ) {
            val cx = this.size.width / 2 + cameraShakeX
            val cy = this.size.height / 2 + cameraShakeY

            val p = engine.player

            if (engine.cameraViewMode == CameraViewMode.CHASE_3D) {
                val cx = this.size.width / 2 + cameraShakeX
                val cy = this.size.height / 2 + cameraShakeY
                val p = engine.player

                val camAngle = p.angle

                val camDistance = 275f  // Distance behind player
                val camHeight = 115f    // Height above ground (slant look)
                val focalLength = 650f  // FOV projection factor

                val camX = p.x - cos(camAngle) * camDistance
                val camY = p.y - sin(camAngle) * camDistance
                val camZ = camHeight

                val forwardX = cos(camAngle)
                val forwardY = sin(camAngle)
                val rightX = -sin(camAngle)
                val rightY = cos(camAngle)

                fun project(wx: Float, wy: Float, wz: Float): Offset? {
                    val dx = wx - camX
                    val dy = wy - camY
                    val dz = wz - camZ

                    val depth = dx * forwardX + dy * forwardY
                    val right = dx * rightX + dy * rightY

                    if (depth < 12f) return null

                    val sx = cx + (right / depth) * focalLength
                    val sy = cy - (dz / depth) * focalLength
                    return Offset(sx, sy)
                }

                // --- 1. RENDER RETRO VAPORWAVE CYBERPUNK SKY & HORIZON ---
                val skyGradient = Brush.verticalGradient(
                    colors = listOf(Color(0xFF030510), Color(0xFF13112E), Color(0xFF281C3F))
                )
                drawRect(
                    brush = skyGradient,
                    topLeft = Offset(0f, 0f),
                    size = Size(this.size.width, cy)
                )

                for (i in 0..12) {
                    val sx = (i * 137 + 45) % this.size.width
                    val sy = (i * 73 + 12) % (cy - 40f)
                    val brightness = (sin((System.currentTimeMillis() + i * 200) / 200f) + 1f) / 2f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.3f + 0.6f * brightness),
                        radius = 2.5f,
                        center = Offset(sx, sy)
                    )
                }

                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFF007F), Color(0xFFDFCC33))
                    ),
                    radius = 70f,
                    center = Offset(cx, cy - 10f)
                )

                drawLine(
                    color = Color(0xFFFF007F),
                    start = Offset(0f, cy),
                    end = Offset(this.size.width, cy),
                    strokeWidth = 3f
                )

                val groundColor = Color(0xFF0C0D12)
                drawRect(
                    color = groundColor,
                    topLeft = Offset(0f, cy),
                    size = Size(this.size.width, this.size.height - cy)
                )

                val playerGridX = (p.x / TILE_SIZE).toInt()
                val playerGridY = (p.y / TILE_SIZE).toInt()
                val gridRadius = 14
                val startGridX = (playerGridX - gridRadius).coerceAtLeast(0)
                val endGridX = (playerGridX + gridRadius).coerceAtMost(MAP_GRID_SIZE - 1)
                val startGridY = (playerGridY - gridRadius).coerceAtLeast(0)
                val endGridY = (playerGridY + gridRadius).coerceAtMost(MAP_GRID_SIZE - 1)

                val groundLayer = mutableListOf<Triple<Int, Int, Float>>()
                for (x in startGridX..endGridX) {
                    for (y in startGridY..endGridY) {
                        val tile = engine.getTileBase(x, y)
                        if (tile == TileType.ROAD || tile == TileType.SIDEWALK || tile == TileType.GRASS || tile == TileType.WATER) {
                            val tcX = x * TILE_SIZE + TILE_SIZE / 2
                            val tcY = y * TILE_SIZE + TILE_SIZE / 2
                            val distToCam = sqrt((tcX - camX) * (tcX - camX) + (tcY - camY) * (tcY - camY))
                            groundLayer.add(Triple(x, y, distToCam))
                        }
                    }
                }
                groundLayer.sortByDescending { it.third }
                
                groundLayer.forEach { (x, y, _) ->
                    val tile = engine.getTileBase(x, y)
                    val tileLeft = x * TILE_SIZE
                    val tileTop = y * TILE_SIZE
                    val tileRight = tileLeft + TILE_SIZE
                    val tileBottom = tileTop + TILE_SIZE

                    val p1 = project(tileLeft, tileTop, 0f)
                    val p2 = project(tileRight, tileTop, 0f)
                    val p3 = project(tileRight, tileBottom, 0f)
                    val p4 = project(tileLeft, tileBottom, 0f)

                    if (p1 != null && p2 != null && p3 != null && p4 != null) {
                        drawSolidQuad(p1, p2, p3, p4, tile.color)

                        if (tile == TileType.ROAD) {
                            if (y == 6 || y == 14 || y == 22) {
                                val lpStart = project(tileLeft, tileTop + TILE_SIZE / 2f, 0f)
                                val lpEnd = project(tileRight, tileTop + TILE_SIZE / 2f, 0f)
                                if (lpStart != null && lpEnd != null) {
                                    drawLine(color = Color(0xFFDFCC33), start = lpStart, end = lpEnd, strokeWidth = 2.5f)
                                }
                            }
                            if (x == 7 || x == 15 || x == 23) {
                                val lpStart = project(tileLeft + TILE_SIZE / 2f, tileTop, 0f)
                                val lpEnd = project(tileLeft + TILE_SIZE / 2f, tileBottom, 0f)
                                if (lpStart != null && lpEnd != null) {
                                    drawLine(color = Color(0xFFDFCC33), start = lpStart, end = lpEnd, strokeWidth = 2.5f)
                                }
                            }
                        }

                        if (x == 15 && y == 15) {
                            for (hz in listOf(0f, 15f, 30f)) {
                                val rc = project(tileLeft + TILE_SIZE / 2f, tileTop + TILE_SIZE / 2f, hz)
                                if (rc != null) {
                                    val depth = (tileLeft + TILE_SIZE / 2f - camX) * forwardX + (tileTop + TILE_SIZE / 2f - camY) * forwardY
                                    val scaledRadius = 55f * focalLength / depth.coerceAtLeast(1f)
                                    drawCircle(
                                        color = Color(0x60FFFF00),
                                        radius = scaledRadius,
                                        center = rc,
                                        style = Stroke(width = 2.5f)
                                    )
                                }
                            }
                        }
                        if (x == 25 && y == 10) {
                            for (hz in listOf(0f, 20f, 40f)) {
                                val rc = project(tileLeft + TILE_SIZE / 2f, tileTop + TILE_SIZE / 2f, hz)
                                if (rc != null) {
                                    val depth = (tileLeft + TILE_SIZE / 2f - camX) * forwardX + (tileTop + TILE_SIZE / 2f - camY) * forwardY
                                    val scaledRadius = 75f * focalLength / depth.coerceAtLeast(1f)
                                    drawCircle(
                                        color = Color(0x6000FFFF),
                                        radius = scaledRadius,
                                        center = rc,
                                        style = Stroke(width = 3f)
                                    )
                                }
                            }
                        }
                    }
                }

                engine.skidMarks.toList().forEach { skid ->
                    val pStart = project(skid.startX, skid.startY, 0f)
                    val pEnd = project(skid.endX, skid.endY, 0f)
                    if (pStart != null && pEnd != null) {
                        val averageDepth = ((skid.startX - camX) * forwardX + (skid.startY - camY) * forwardY + (skid.endX - camX) * forwardX + (skid.endY - camY) * forwardY) / 2f
                        val strokeSize = (5f * focalLength / averageDepth.coerceAtLeast(1f)).coerceIn(1.5f, 10f)
                        drawLine(
                            color = Color.Black.copy(alpha = skid.alpha),
                            start = pStart,
                            end = pEnd,
                            strokeWidth = strokeSize
                        )
                    }
                }

                engine.pickups.toList().forEach { pUp ->
                    if (pUp.active) {
                        val floatZ = 12f + 6f * sin(System.currentTimeMillis() / 150f)
                        val pp = project(pUp.x, pUp.y, floatZ)
                        if (pp != null) {
                            val depth = (pUp.x - camX) * forwardX + (pUp.y - camY) * forwardY
                            val radius = (35f * focalLength / depth.coerceAtLeast(1f)).coerceIn(10f, 80f)
                            drawCircle(
                                color = pUp.type.glowColor.copy(alpha = 0.4f),
                                radius = radius,
                                center = pp
                            )
                            drawCircle(
                                color = pUp.type.glowColor,
                                radius = radius,
                                center = pp,
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }
                }



                val renderSquad = mutableListOf<RenderItem>()

                for (x in startGridX..endGridX) {
                    for (y in startGridY..endGridY) {
                        val tile = engine.getTileBase(x, y)
                        if (tile == TileType.BUILDING) {
                            val tcX = x * TILE_SIZE + TILE_SIZE / 2
                            val tcY = y * TILE_SIZE + TILE_SIZE / 2
                            val dist = (tcX - camX) * forwardX + (tcY - camY) * forwardY
                            renderSquad.add(RenderItem.BuildingItem(x, y, dist))
                        }
                    }
                }

                engine.vehicles.toList().forEach { car ->
                    val dist = (car.x - camX) * forwardX + (car.y - camY) * forwardY
                    renderSquad.add(RenderItem.VehicleItem(car, dist))
                }

                engine.npcs.toList().forEach { npc ->
                    val dist = (npc.x - camX) * forwardX + (npc.y - camY) * forwardY
                    renderSquad.add(RenderItem.NPCItem(npc, dist))
                }

                if (!p.isDriving) {
                    val dist = (p.x - camX) * forwardX + (p.y - camY) * forwardY
                    renderSquad.add(RenderItem.PlayerItem(p, dist))
                }

                engine.projectiles.toList().forEach { proj ->
                    val dist = (proj.x - camX) * forwardX + (proj.y - camY) * forwardY
                    renderSquad.add(RenderItem.ProjectileItem(proj, dist))
                }

                if (engine.heliSpawned) {
                    val dist = (engine.heliX - camX) * forwardX + (engine.heliY - camY) * forwardY
                    renderSquad.add(RenderItem.HeliItem(dist))
                }

                renderSquad.sortByDescending { it.sortDist }

                renderSquad.forEach { item ->
                    val distSafe = item.sortDist.coerceAtLeast(12f)
                    when (item) {
                        is RenderItem.BuildingItem -> {
                            val x = item.gx
                            val y = item.gy
                            val tileLeft = x * TILE_SIZE
                            val tileTop = y * TILE_SIZE
                            val tileRight = tileLeft + TILE_SIZE
                            val tileBottom = tileTop + TILE_SIZE

                            val rawHeight = (150f + ((x * 17 + y * 23) % 4) * 60f) * engine.buildingHeightMultiplier
                            
                            val gc1 = project(tileLeft, tileTop, 0f)
                            val gc2 = project(tileRight, tileTop, 0f)
                            val gc3 = project(tileRight, tileBottom, 0f)
                            val gc4 = project(tileLeft, tileBottom, 0f)

                            val rc1 = project(tileLeft, tileTop, rawHeight)
                            val rc2 = project(tileRight, tileTop, rawHeight)
                            val rc3 = project(tileRight, tileBottom, rawHeight)
                            val rc4 = project(tileLeft, tileBottom, rawHeight)

                            if (gc1 != null && gc2 != null && gc3 != null && gc4 != null &&
                                rc1 != null && rc2 != null && rc3 != null && rc4 != null) {

                                val westColor = Color(0xFF141723)
                                drawSolidQuad(gc4, gc1, rc1, rc4, westColor)

                                val northColor = Color(0xFF11131A)
                                drawSolidQuad(gc1, gc2, rc2, rc1, northColor)

                                val southColor = Color(0xFF1B1D29)
                                drawSolidQuad(gc3, gc4, rc4, rc3, southColor)

                                val eastColor = Color(0xFF282F40)
                                drawSolidQuad(gc2, gc3, rc3, rc2, eastColor)

                                val roofBaseColor = Color(0xFF0F1117)
                                drawSolidQuad(rc1, rc2, rc3, rc4, roofBaseColor)

                                val neonColor = when ((x + y) % 3) {
                                    0 -> Color(0xFF00FFCC)
                                    1 -> Color(0xFFFF007F)
                                    else -> Color(0xFFDFCC33)
                                }
                                val roofPath = Path().apply {
                                    moveTo(rc1.x, rc1.y)
                                    lineTo(rc2.x, rc2.y)
                                    lineTo(rc3.x, rc3.y)
                                    lineTo(rc4.x, rc4.y)
                                    close()
                                }
                                drawPath(roofPath, color = neonColor, style = Stroke(width = 2.5f))

                                val levels = (rawHeight / 40f).toInt().coerceIn(2, 8)
                                for (level in 1..levels) {
                                    val floorZ = level * 35f
                                    val wp1 = project(tileLeft + TILE_SIZE*0.25f, tileTop, floorZ)
                                    val wp2 = project(tileLeft + TILE_SIZE*0.75f, tileTop, floorZ)
                                    if (wp1 != null && wp2 != null) {
                                        val winColor = if ((x*y + level) % 3 == 0) Color(0xED00FFCC) else Color(0xEDFFFF70)
                                        drawCircle(color = winColor, radius = 2.5f, center = wp1)
                                        drawCircle(color = winColor, radius = 2.5f, center = wp2)
                                    }
                                }

                                if ((x * y) % 5 == 0) {
                                    val rx = (rc1.x + rc3.x) / 2f
                                    val ry = (rc1.y + rc3.y) / 2f
                                    drawCircle(
                                        color = Color(0xFFFF007F),
                                        radius = 12f,
                                        center = Offset(rx, ry),
                                        style = Stroke(width = 1.2f)
                                    )
                                }
                            }
                        }

                        is RenderItem.VehicleItem -> {
                            val car = item.car
                            val carW = 90f
                            val carH = 50f
                            val cosA = cos(car.angle)
                            val sinA = sin(car.angle)
                            val hw = carW / 2
                            val hh = carH / 2

                            val cornersGround = listOf(
                                Offset(-hw, -hh),
                                Offset(hw, -hh),
                                Offset(hw, hh),
                                Offset(-hw, hh)
                            ).map { Offset(car.x + it.x * cosA - it.y * sinA, car.y + it.x * sinA + it.y * cosA) }

                            val gc1 = project(cornersGround[0].x, cornersGround[0].y, 0f)
                            val gc2 = project(cornersGround[1].x, cornersGround[1].y, 0f)
                            val gc3 = project(cornersGround[2].x, cornersGround[2].y, 0f)
                            val gc4 = project(cornersGround[3].x, cornersGround[3].y, 0f)

                            val bc1 = project(cornersGround[0].x, cornersGround[0].y, 20f)
                            val bc2 = project(cornersGround[1].x, cornersGround[1].y, 20f)
                            val bc3 = project(cornersGround[2].x, cornersGround[2].y, 20f)
                            val bc4 = project(cornersGround[3].x, cornersGround[3].y, 20f)

                            val cornersRoof = listOf(
                                Offset(-hw * 0.4f, -hh * 0.7f),
                                Offset(hw * 0.5f, -hh * 0.7f),
                                Offset(hw * 0.5f, hh * 0.7f),
                                Offset(-hw * 0.4f, hh * 0.7f)
                            ).map { Offset(car.x + it.x * cosA - it.y * sinA, car.y + it.x * sinA + it.y * cosA) }

                            val rc1 = project(cornersRoof[0].x, cornersRoof[0].y, 34f)
                            val rc2 = project(cornersRoof[1].x, cornersRoof[1].y, 34f)
                            val rc3 = project(cornersRoof[2].x, cornersRoof[2].y, 34f)
                            val rc4 = project(cornersRoof[3].x, cornersRoof[3].y, 34f)

                            if (gc1 != null && gc2 != null && gc3 != null && gc4 != null &&
                                bc1 != null && bc2 != null && bc3 != null && bc4 != null &&
                                rc1 != null && rc2 != null && rc3 != null && rc4 != null) {

                                val shadowPath = Path().apply {
                                    val ofs = Offset(4f, 5f)
                                    moveTo(gc1.x + ofs.x, gc1.y + ofs.y)
                                    lineTo(gc2.x + ofs.x, gc2.y + ofs.y)
                                    lineTo(gc3.x + ofs.x, gc3.y + ofs.y)
                                    lineTo(gc4.x + ofs.x, gc4.y + ofs.y)
                                    close()
                                }
                                drawPath(shadowPath, color = Color.Black.copy(alpha = 0.4f))

                                val baseColor = car.type.baseColor
                                val shadowColor = Color(
                                    (baseColor.red * 0.75f).coerceIn(0f, 1f),
                                    (baseColor.green * 0.75f).coerceIn(0f, 1f),
                                    (baseColor.blue * 0.75f).coerceIn(0f, 1f)
                                )

                                drawSolidQuad(gc1, gc2, bc2, bc1, shadowColor)
                                drawSolidQuad(gc2, gc3, bc3, bc2, baseColor)
                                drawSolidQuad(gc3, gc4, bc4, bc3, shadowColor)
                                drawSolidQuad(gc4, gc1, bc1, bc4, baseColor)

                                drawSolidQuad(bc1, bc2, bc3, bc4, baseColor)

                                val cabGlass = Color(0xB587CEEB)
                                drawSolidQuad(bc1, bc2, rc2, rc1, cabGlass)
                                drawSolidQuad(bc3, bc4, rc4, rc3, cabGlass)
                                drawSolidQuad(bc2, bc3, rc3, rc2, cabGlass)
                                drawSolidQuad(bc4, bc1, rc1, rc4, cabGlass)

                                drawSolidQuad(rc1, rc2, rc3, rc4, baseColor)

                                if (car.type == VehicleType.POLICE) {
                                    val sx = (rc1.x + rc3.x) / 2f
                                    val sy = (rc1.y + rc3.y) / 2f
                                    val flashRed = (System.currentTimeMillis() / 150) % 2 == 0L
                                    drawCircle(
                                        color = if (flashRed) Color.Red else Color.Blue,
                                        radius = (14f * focalLength / distSafe).coerceIn(4f, 25f),
                                        center = Offset(sx, sy)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = (5f * focalLength / distSafe).coerceIn(1.5f, 8f),
                                        center = Offset(sx, sy)
                                    )
                                }

                                if (car.type == VehicleType.TANK) {
                                    val tx = (bc1.x + bc3.x) / 2f
                                    val ty = (bc1.y + bc3.y) / 2f
                                    val rSize = (22f * focalLength / distSafe).coerceIn(6f, 50f)
                                    drawCircle(color = Color(0xFF283B2A), radius = rSize, center = Offset(tx, ty))

                                    val barrelEndWorldX = car.x + cos(p.angle) * 75f
                                    val barrelEndWorldY = car.y + sin(p.angle) * 75f
                                    val pBarrel = project(barrelEndWorldX, barrelEndWorldY, 25f)
                                    if (pBarrel != null) {
                                        val bThickness = (9f * focalLength / distSafe).coerceIn(2f, 18f)
                                        drawLine(
                                            color = Color(0xFF1E2D1F),
                                            start = Offset(tx, ty),
                                            end = pBarrel,
                                            strokeWidth = bThickness
                                        )
                                    }
                                }

                                if (car.speed != 0f) {
                                    val frontCenterX = (cornersGround[1].x + cornersGround[2].x) / 2f
                                    val frontCenterY = (cornersGround[1].y + cornersGround[2].y) / 2f
                                    val headlightLen = 150f
                                    val bflx = frontCenterX + cos(car.angle - 0.2f) * headlightLen
                                    val bfly = frontCenterY + sin(car.angle - 0.2f) * headlightLen
                                    val bfrx = frontCenterX + cos(car.angle + 0.2f) * headlightLen
                                    val bfry = frontCenterY + sin(car.angle + 0.2f) * headlightLen

                                    val scrFront = project(frontCenterX, frontCenterY, 5f)
                                    val scrFl = project(bflx, bfly, 0f)
                                    val scrFr = project(bfrx, bfry, 0f)

                                    if (scrFront != null && scrFl != null && scrFr != null) {
                                        val hPath = Path().apply {
                                            moveTo(scrFront.x, scrFront.y)
                                            lineTo(scrFl.x, scrFl.y)
                                            lineTo(scrFr.x, scrFr.y)
                                            close()
                                        }
                                        drawPath(hPath, color = Color(0x35FFFF20))
                                    }
                                }
                            }
                        }

                        is RenderItem.NPCItem -> {
                            val npc = item.npc
                            val colorShirt = when (npc.type) {
                                NPCType.PEDESTRIAN -> Color(0xFF4682B4)
                                NPCType.POLICE -> Color(0xFF000080)
                                NPCType.GANGSTER -> Color(0xFF800080)
                                NPCType.MISSION_CONTACT -> Color(0xFFFF69B4)
                            }

                            val gp = project(npc.x, npc.y, 0f)
                            val bp = project(npc.x, npc.y, 22f)
                            val hp = project(npc.x, npc.y, 35f)

                            if (gp != null && bp != null && hp != null) {
                                val radius = (15f * focalLength / distSafe).coerceIn(3f, 40f)
                                val thickness = (33f * focalLength / distSafe).coerceIn(5f, 75f)

                                drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = radius * 1.2f, center = gp)

                                drawLine(
                                    color = colorShirt,
                                    start = gp,
                                    end = bp,
                                    strokeWidth = thickness,
                                    cap = StrokeCap.Round
                                )

                                drawCircle(color = Color(0xFFFCD0A1), radius = radius * 0.7f, center = hp)

                                val armsWorldX = npc.x + cos(npc.angle) * 15f
                                val armsWorldY = npc.y + sin(npc.angle) * 15f
                                val armP = project(armsWorldX, armsWorldY, 18f)
                                if (armP != null) {
                                    drawCircle(color = Color(0xFFFCD0A1), radius = radius * 0.35f, center = armP)
                                }

                                val labelText = when (npc.type) {
                                    NPCType.PEDESTRIAN -> "${npc.activityEmoji} ${npc.activityText}"
                                    NPCType.GANGSTER -> "${npc.activityEmoji} ${npc.activityText}"
                                    NPCType.POLICE -> if (engine.wantedStars > 0) "🚨 CHASE" else "👮 Patrol"
                                    NPCType.MISSION_CONTACT -> " Misty 🗣️"
                                }
                                val fontSizeScaled = (18f * focalLength / distSafe).coerceIn(10f, 23f)
                                val paintText = android.graphics.Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textSize = fontSizeScaled
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isFakeBoldText = true
                                }
                                val paintShadow = android.graphics.Paint().apply {
                                    color = android.graphics.Color.parseColor("#E507080B")
                                    textSize = fontSizeScaled + 1f
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isFakeBoldText = true
                                }
                                drawContext.canvas.nativeCanvas.drawText(labelText, hp.x, hp.y - radius - 5f, paintShadow)
                                drawContext.canvas.nativeCanvas.drawText(labelText, hp.x - 1f, hp.y - radius - 6f, paintText)

                                if (npc.health < npc.maxHealth) {
                                    val barW = radius * 2.5f
                                    drawRect(
                                        color = Color.DarkGray,
                                        topLeft = Offset(hp.x - barW/2, hp.y - radius - 25f),
                                        size = Size(barW, 4f)
                                    )
                                    drawRect(
                                        color = Color.Green,
                                        topLeft = Offset(hp.x - barW/2, hp.y - radius - 25f),
                                        size = Size(barW * (npc.health.toFloat() / npc.maxHealth), 4f)
                                    )
                                }
                            }
                        }

                        is RenderItem.PlayerItem -> {
                            val pl = item.pl
                            val gp = project(pl.x, pl.y, 0f)
                            val bp = project(pl.x, pl.y, 22f)
                            val hp = project(pl.x, pl.y, 35f)

                            if (gp != null && bp != null && hp != null) {
                                val radius = (15f * focalLength / distSafe).coerceIn(3f, 40f)
                                val thickness = (33f * focalLength / distSafe).coerceIn(5f, 75f)

                                drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = radius * 1.2f, center = gp)

                                drawLine(
                                    color = Color(0xFF0D5F2C),
                                    start = gp,
                                    end = bp,
                                    strokeWidth = thickness,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFF1F1F1F),
                                    start = gp,
                                    end = bp,
                                    strokeWidth = thickness * 0.75f
                                )

                                drawCircle(color = Color(0xFFFCD0A1), radius = radius * 0.7f, center = hp)

                                val armAngle = pl.angle
                                val armsWorldX = pl.x + cos(armAngle) * 16f
                                val armsWorldY = pl.y + sin(armAngle) * 16f
                                val armP = project(armsWorldX, armsWorldY, 18f)
                                if (armP != null) {
                                    drawCircle(color = Color(0xFFFCD0A1), radius = radius * 0.35f, center = armP)

                                    if (pl.activeWeapon != WeaponType.FISTS) {
                                        val muzzleWorldX = armsWorldX + cos(armAngle) * 15f
                                        val muzzleWorldY = armsWorldY + sin(armAngle) * 15f
                                        val muzzleP = project(muzzleWorldX, muzzleWorldY, 18f)
                                        if (muzzleP != null) {
                                            drawLine(
                                                color = Color.Gray,
                                                start = armP,
                                                end = muzzleP,
                                                strokeWidth = 3f
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is RenderItem.ProjectileItem -> {
                            val proj = item.proj
                            val pp = project(proj.x, proj.y, 16f)
                            if (pp != null) {
                                val pSize = (proj.isRocket.let { if (it) 10f else 4f } * focalLength / distSafe).coerceIn(1.5f, 30f)
                                if (proj.isRocket) {
                                    drawCircle(color = Color.Yellow, radius = pSize, center = pp)
                                    drawCircle(color = Color.Red, radius = pSize * 1.8f, center = pp, style = Stroke(width = 2f))
                                } else {
                                    val prevX = proj.x - proj.vx * 12f
                                    val prevY = proj.y - proj.vy * 12f
                                    val pPrev = project(prevX, prevY, 16f)
                                    if (pPrev != null) {
                                        drawLine(
                                            color = Color(0xFFFFA500),
                                            start = pPrev,
                                            end = pp,
                                            strokeWidth = 3f
                                        )
                                    }
                                }
                            }
                        }

                        is RenderItem.HeliItem -> {
                            val hx = engine.heliX
                            val hy = engine.heliY
                            val hz = 170f

                            val pCenter = project(hx, hy, hz)
                            val pTail = project(hx - 70f, hy, hz)
                            val pShadow = project(hx, hy, 0f)

                            if (pCenter != null) {
                                val sizeFactor = (40f * focalLength / distSafe).coerceIn(10f, 150f)

                                if (pShadow != null) {
                                    drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = sizeFactor, center = pShadow)
                                }

                                drawCircle(color = Color(0xFF4C4F5A), radius = sizeFactor * 0.8f, center = pCenter)

                                if (pTail != null) {
                                    drawLine(
                                        color = Color(0xFF2E3036),
                                        start = pCenter,
                                        end = pTail,
                                        strokeWidth = sizeFactor * 0.4f
                                    )

                                    val rotTime = (System.currentTimeMillis() / 40f).toFloat()
                                    val trxOffset = cos(rotTime * 2) * (sizeFactor * 0.5f)
                                    val tryOffset = sin(rotTime * 2) * (sizeFactor * 0.5f)
                                    drawLine(
                                        color = Color.LightGray,
                                        start = Offset(pTail.x - trxOffset, pTail.y - tryOffset),
                                        end = Offset(pTail.x + trxOffset, pTail.y + tryOffset),
                                        strokeWidth = 2f
                                    )
                                }

                                val rotTime = (System.currentTimeMillis() / 40f).toFloat()
                                val rxOffset = cos(rotTime) * (sizeFactor * 2.5f)
                                val ryOffset = sin(rotTime) * (sizeFactor * 2.5f)
                                drawLine(
                                    color = Color.White,
                                    start = Offset(pCenter.x - rxOffset, pCenter.y - ryOffset),
                                    end = Offset(pCenter.x + rxOffset, pCenter.y + ryOffset),
                                    strokeWidth = 2.5f
                                )

                                drawRect(
                                    color = Color.DarkGray,
                                    topLeft = Offset(pCenter.x - sizeFactor, pCenter.y - sizeFactor - 20f),
                                    size = Size(sizeFactor * 2f, 8f)
                                )
                                drawRect(
                                    color = Color.Red,
                                    topLeft = Offset(pCenter.x - sizeFactor, pCenter.y - sizeFactor - 20f),
                                    size = Size(sizeFactor * 2f * (engine.heliHealth / 200f), 8f)
                                )
                            }
                        }
                    }
                }

                engine.particles.forEach { part ->
                    val partHeight = 15f + (part.size * 10f) * (1f - part.life)
                    val pp = project(part.x, part.y, partHeight)
                    if (pp != null) {
                        val pDepth = (part.x - camX) * forwardX + (part.y - camY) * forwardY
                        val radius = (part.size * part.life * focalLength / pDepth.coerceAtLeast(1f)).coerceIn(1.5f, 60f)
                        drawCircle(
                            color = part.color.copy(alpha = part.life),
                            radius = radius,
                            center = pp
                        )
                    }
                }

                if (engine.activeTargetX != -1f) {
                    val tx = engine.activeTargetX
                    val ty = engine.activeTargetY
                    val bBottom = project(tx, ty, 0f)
                    val bTop = project(tx, ty, 200f)
                    if (bBottom != null && bTop != null) {
                        val pulse = (sin(System.currentTimeMillis() / 150f) + 1f) / 2f
                        val beaconColor = Color(0x75DFCC33).copy(alpha = 0.3f + 0.3f * pulse)

                        val depth = (tx - camX) * forwardX + (ty - camY) * forwardY
                        val thickness = (80f * focalLength / depth.coerceAtLeast(1f)).coerceIn(5f, 150f)
                        drawLine(
                            color = beaconColor,
                            start = bBottom,
                            end = bTop,
                            strokeWidth = thickness,
                            cap = StrokeCap.Round
                        )
                        val arrowZ = 120f + 10f * sin(System.currentTimeMillis() / 100f)
                        val pArrow = project(tx, ty, arrowZ)
                        if (pArrow != null) {
                            val aSize = (25f * focalLength / depth.coerceAtLeast(1f)).coerceIn(8f, 60f)
                            val paintText = android.graphics.Paint().apply {
                                color = android.graphics.Color.YELLOW
                                textSize = aSize * 1.5f
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                            drawContext.canvas.nativeCanvas.drawText("▼", pArrow.x, pArrow.y, paintText)
                        }
                    }
                }
            } else {
                // TRANSLATE TO VIEWPORT CAMERA OFFSET
                translate(left = cx - p.x, top = cy - p.y) {

                // Calculate screen boundaries in world space to cull rendering
                val screenLeft = p.x - this.size.width / 2 - 300f
                val screenRight = p.x + this.size.width / 2 + 300f
                val screenTop = p.y - this.size.height / 2 - 300f
                val screenBottom = p.y + this.size.height / 2 + 300f

                val startGridX = (screenLeft / TILE_SIZE).toInt().coerceAtLeast(0)
                val endGridX = (screenRight / TILE_SIZE).toInt().coerceAtMost(MAP_GRID_SIZE - 1)
                val startGridY = (screenTop / TILE_SIZE).toInt().coerceAtLeast(0)
                val endGridY = (screenBottom / TILE_SIZE).toInt().coerceAtMost(MAP_GRID_SIZE - 1)

                // 1. Draw Tile Grids on ground level
                for (x in startGridX..endGridX) {
                    for (y in startGridY..endGridY) {
                        val tile = engine.getTileBase(x, y)
                        val tileLeft = x * TILE_SIZE
                        val tileTop = y * TILE_SIZE

                        // Draw flat non-obstructing ground base FIRST to prevent clipping artifacts
                        if (tile == TileType.ROAD || tile == TileType.SIDEWALK || tile == TileType.GRASS || tile == TileType.WATER) {
                            drawRect(
                                color = tile.color,
                                topLeft = Offset(tileLeft, tileTop),
                                size = Size(TILE_SIZE, TILE_SIZE)
                            )

                            // Render road dashed line markers
                            if (tile == TileType.ROAD) {
                                if (y == 6 || y == 14 || y == 22) {
                                    drawDashedLine(
                                        Color(0xFFDFCC33),
                                        Offset(tileLeft, tileTop + TILE_SIZE / 2),
                                        Offset(tileLeft + TILE_SIZE, tileTop + TILE_SIZE / 2)
                                    )
                                }
                                if (x == 7 || x == 15 || x == 23) {
                                    drawDashedLine(
                                        Color(0xFFDFCC33),
                                        Offset(tileLeft + TILE_SIZE / 2, tileTop),
                                        Offset(tileLeft + TILE_SIZE / 2, tileTop + TILE_SIZE)
                                    )
                                }
                            }
                        }

                        // Render static landmark rings on ground
                        // Phone Booth (15, 15)
                        if (x == 15 && y == 15) {
                            drawCircle(
                                color = Color(0x75FFFF00),
                                radius = 60f,
                                center = Offset(tileLeft + TILE_SIZE/2, tileTop + TILE_SIZE/2)
                            )
                        }
                        // Pay N Spray (25, 10)
                        if (x == 25 && y == 10) {
                            drawCircle(
                                color = Color(0x7500FFFF),
                                radius = 80f,
                                center = Offset(tileLeft + TILE_SIZE/2, tileTop + TILE_SIZE/2)
                            )
                        }
                    }
                }

                // 2. Persistent Skid Marks on ground
                engine.skidMarks.toList().forEach { skid ->
                    drawLine(
                        color = Color.Black.copy(alpha = skid.alpha),
                        start = Offset(skid.startX, skid.startY),
                        end = Offset(skid.endX, skid.endY),
                        strokeWidth = 5f
                    )
                }

                // 3. Draw Pickups on ground
                engine.pickups.toList().forEach { pickup ->
                    if (pickup.active) {
                        drawCircle(
                            color = pickup.type.glowColor.copy(alpha = 0.4f),
                            radius = 35f,
                            center = Offset(pickup.x, pickup.y)
                        )
                        drawCircle(
                            color = pickup.type.glowColor,
                            radius = 35f,
                            center = Offset(pickup.x, pickup.y),
                            style = Stroke(width = 2f)
                        )
                    }
                }

                // 3b. Volumetric 3D Towers/Skyscrapers
                for (x in startGridX..endGridX) {
                    for (y in startGridY..endGridY) {
                        val tile = engine.getTileBase(x, y)
                        val tileLeft = x * TILE_SIZE
                        val tileTop = y * TILE_SIZE
                        val tileRight = tileLeft + TILE_SIZE
                        val tileBottom = tileTop + TILE_SIZE

                        if (tile == TileType.BUILDING) {
                            if (engine.use3DMode) {
                                // Dynamic varied skyscraper skyline heights based on coordinate hashing
                                val rawHeight = (150f + ((x * 17 + y * 23) % 4) * 60f) * engine.buildingHeightMultiplier
                                val scale = rawHeight * engine.perspectiveFactor

                                // Four corners representing ground base level
                                val c1g = Offset(tileLeft, tileTop)
                                val c2g = Offset(tileRight, tileTop)
                                val c3g = Offset(tileRight, tileBottom)
                                val c4g = Offset(tileLeft, tileBottom)

                                // Project roof outline outwards from the player's focal point (radial perspective)
                                val c1r = Offset(c1g.x + (c1g.x - p.x) * scale, c1g.y + (c1g.y - p.y) * scale)
                                val c2r = Offset(c2g.x + (c2g.x - p.x) * scale, c2g.y + (c2g.y - p.y) * scale)
                                val c3r = Offset(c3g.x + (c3g.x - p.x) * scale, c3g.y + (c3g.y - p.y) * scale)
                                val c4r = Offset(c4g.x + (c4g.x - p.x) * scale, c4g.y + (c4g.y - p.y) * scale)

                                // Apply architectural direction-based light shadows (3D sun shading)
                                // 1. North Facing Wall (shaded dark)
                                val northColor = Color(0xFF11131A)
                                drawSolidQuad(c1g, c2g, c2r, c1r, northColor)

                                // 2. East Facing Wall (highlighted bright)
                                val eastColor = Color(0xFF282F40)
                                drawSolidQuad(c2g, c3g, c3r, c2r, eastColor)

                                // 3. South Facing Wall (neutral dark)
                                val southColor = Color(0xFF1B1D29)
                                drawSolidQuad(c3g, c4g, c4r, c3r, southColor)

                                // 4. West Facing Wall (ambient shadow)
                                val westColor = Color(0xFF141723)
                                drawSolidQuad(c4g, c1g, c1r, c4r, westColor)

                                // 5. Draw flat solid concrete roof panel on top of columns
                                val roofBaseColor = Color(0xFF0F1117)
                                drawSolidQuad(c1r, c2r, c3r, c4r, roofBaseColor)

                                // Glowing retro neon outlines along the roof perimeter
                                val neonColor = when ((x + y) % 3) {
                                    0 -> Color(0xFF00FFCC)     // Cyber Cyan
                                    1 -> Color(0xFFFF007F)     // Hot Hot Pink
                                    else -> Color(0xFFDFCC33)  // Retro Gold
                                }

                                val roofPath = Path().apply {
                                    moveTo(c1r.x, c1r.y)
                                    lineTo(c2r.x, c2r.y)
                                    lineTo(c3r.x, c3r.y)
                                    lineTo(c4r.x, c4r.y)
                                    close()
                                }
                                drawPath(
                                    roofPath,
                                    color = neonColor,
                                    style = Stroke(width = 3f)
                                )

                                // Additional roof utilities (e.g. Helipads on top of tallest buildings)
                                if ((x * y) % 5 == 0) {
                                    val rx = (c1r.x + c3r.x) / 2f
                                    val ry = (c1r.y + c3r.y) / 2f
                                    drawCircle(
                                        color = Color(0x3300FFCC),
                                        radius = 20f,
                                        center = Offset(rx, ry)
                                    )
                                    drawCircle(
                                        color = Color(0xFF00FFCC),
                                        radius = 20f,
                                        center = Offset(rx, ry),
                                        style = Stroke(width = 1.5f)
                                    )
                                }
                            } else {
                                // Standard Flat 2D rendering mode
                                drawRect(
                                    color = TileType.BUILDING.color,
                                    topLeft = Offset(tileLeft, tileTop),
                                    size = Size(TILE_SIZE, TILE_SIZE)
                                )
                                val neonColor = when ((x + y) % 3) {
                                    0 -> Color(0xFF00FFCC)
                                    1 -> Color(0xFFFF007F)
                                    else -> Color(0xFFDFCC33)
                                }
                                drawRect(
                                    color = neonColor,
                                    topLeft = Offset(tileLeft, tileTop),
                                    size = Size(TILE_SIZE, TILE_SIZE),
                                    style = Stroke(width = 3f)
                                )
                            }
                        }
                    }
                }

                // 4. Draw Vehicles (Dynamic 3D Block hulls vs Flat rotated rectangles)
                engine.vehicles.toList().forEach { car ->
                    if (engine.use3DMode) {
                        val carW = 90f
                        val carH = 50f
                        val cosA = cos(car.angle)
                        val sinA = sin(car.angle)
                        val hw = carW / 2
                        val hh = carH / 2

                        // Base ground coordinate corners
                        val cornersGround = listOf(
                            Offset(-hw, -hh), // Front left
                            Offset(hw, -hh),  // Front right
                            Offset(hw, hh),   // Back right
                            Offset(-hw, hh)   // Back left
                        ).map { Offset(car.x + it.x * cosA - it.y * sinA, car.y + it.x * sinA + it.y * cosA) }

                        val scaleBody = 20f * engine.perspectiveFactor
                        val scaleRoof = 34f * engine.perspectiveFactor

                        // Body level vertices
                        val cornersBody = cornersGround.map {
                            Offset(it.x + (it.x - p.x) * scaleBody, it.y + (it.y - p.y) * scaleBody)
                        }

                        // Cabin roof vertices (shrunked slightly for windshield slopes)
                        val cornersRoof = listOf(
                            Offset(-hw * 0.4f, -hh * 0.7f),
                            Offset(hw * 0.5f, -hh * 0.7f),
                            Offset(hw * 0.5f, hh * 0.7f),
                            Offset(-hw * 0.4f, hh * 0.7f)
                        ).map {
                            val rotated = Offset(car.x + it.x * cosA - it.y * sinA, car.y + it.x * sinA + it.y * cosA)
                            Offset(rotated.x + (rotated.x - p.x) * scaleRoof, rotated.y + (rotated.y - p.y) * scaleRoof)
                        }

                        // Draw lower vehicle ground shadows
                        val shadowPath = Path().apply {
                            val ofs = Offset(10f, 12f)
                            val first = cornersGround[0] + ofs
                            moveTo(first.x, first.y)
                            for (i in 1..3) {
                                val pt = cornersGround[i] + ofs
                                lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(shadowPath, color = Color.Black.copy(alpha = 0.35f))

                        // Draw shaded body quads (Ground to Body panel)
                        val baseColor = car.type.baseColor
                        val shadowColor = Color(
                            (baseColor.red * 0.75f).coerceIn(0f, 1f),
                            (baseColor.green * 0.75f).coerceIn(0f, 1f),
                            (baseColor.blue * 0.75f).coerceIn(0f, 1f)
                        )

                        // 3D Side panels
                        drawSolidQuad(cornersGround[0], cornersGround[1], cornersBody[1], cornersBody[0], shadowColor) // Side face
                        drawSolidQuad(cornersGround[1], cornersGround[2], cornersBody[2], cornersBody[1], baseColor)   // Front bumper face
                        drawSolidQuad(cornersGround[2], cornersGround[3], cornersBody[3], cornersBody[2], shadowColor) // Side face
                        drawSolidQuad(cornersGround[3], cornersGround[0], cornersBody[0], cornersBody[3], baseColor)   // Rear bumper face

                        // Flat body trunk and hood top surface
                        drawSolidQuad(cornersBody[0], cornersBody[1], cornersBody[2], cornersBody[3], baseColor)

                        // Cabin windows and windshield (sloping to roof)
                        val cabGlass = Color(0xB087CEEB)
                        drawSolidQuad(cornersBody[0], cornersBody[1], cornersRoof[1], cornersRoof[0], cabGlass) // Front windshield
                        drawSolidQuad(cornersBody[3], cornersBody[2], cornersRoof[2], cornersRoof[3], cabGlass) // Rear window
                        drawSolidQuad(cornersBody[1], cornersBody[2], cornersRoof[2], cornersRoof[1], cabGlass) // Left window
                        drawSolidQuad(cornersBody[3], cornersBody[0], cornersRoof[0], cornersRoof[3], cabGlass) // Right window

                        // Flat cabin solid roof top
                        drawSolidQuad(cornersRoof[0], cornersRoof[1], cornersRoof[2], cornersRoof[3], baseColor)

                        // flashing neon cop sirens in 3D center
                        if (car.type == VehicleType.POLICE) {
                            val rCenterX = (cornersRoof[0].x + cornersRoof[2].x) / 2f
                            val rCenterY = (cornersRoof[0].y + cornersRoof[2].y) / 2f
                            val flashRed = (System.currentTimeMillis() / 180) % 2 == 0L
                            
                            // Light flare auras
                            drawCircle(
                                color = if (flashRed) Color.Red.copy(alpha = 0.4f) else Color.Blue.copy(alpha = 0.4f),
                                radius = 22f,
                                center = Offset(rCenterX, rCenterY)
                            )
                            drawCircle(
                                color = if (flashRed) Color.Red else Color.Blue,
                                radius = 7f,
                                center = Offset(rCenterX, rCenterY)
                            )
                        }

                        // Rhino tank turret & canon barrel elevated in 3D too
                        if (car.type == VehicleType.TANK) {
                            val turretScale = 36f * engine.perspectiveFactor
                            val tx = (cornersBody[0].x + cornersBody[2].x) / 2f + (car.x - p.x) * turretScale
                            val ty = (cornersBody[0].y + cornersBody[2].y) / 2f + (car.y - p.y) * turretScale

                            drawCircle(color = Color(0xFF283B2A), radius = 26f, center = Offset(tx, ty))
                            drawCircle(color = Color(0xFF131D14), radius = 26f, center = Offset(tx, ty), style = Stroke(width = 2.5f))

                            val barrelEndX = tx + cos(p.angle) * 80f
                            val barrelEndY = ty + sin(p.angle) * 80f
                            drawLine(
                                color = Color(0xFF213022),
                                start = Offset(tx, ty),
                                end = Offset(barrelEndX, barrelEndY),
                                strokeWidth = 11f
                            )
                        }

                        // Bright headlight beam shapes projection
                        if (car.speed != 0f) {
                            val frontCenterX = (cornersGround[1].x + cornersGround[2].x) / 2f
                            val frontCenterY = (cornersGround[1].y + cornersGround[2].y) / 2f
                            
                            val length = 140f
                            val flx = frontCenterX + cos(car.angle - 0.22f) * length
                            val fly = frontCenterY + sin(car.angle - 0.22f) * length
                            val frx = frontCenterX + cos(car.angle + 0.22f) * length
                            val fry = frontCenterY + sin(car.angle + 0.22f) * length

                            val headlightPath = Path().apply {
                                moveTo(frontCenterX, frontCenterY)
                                lineTo(flx, fly)
                                lineTo(frx, fry)
                                close()
                            }
                            drawPath(headlightPath, color = Color(0x35FFFF20))
                        }
                    } else {
                        // fallback original rotated flat rendering
                        rotate(degrees = Math.toDegrees(car.angle.toDouble()).toFloat(), pivot = Offset(car.x, car.y)) {
                            val carW = 90f
                            val carH = 50f
                            if (car.type == VehicleType.POLICE) {
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(car.x - carW/2, car.y - carH/2),
                                    size = Size(carW, carH),
                                    cornerRadius = CornerRadius(8f)
                                )
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(car.x - carW/2, car.y - carH/2),
                                    size = Size(carW/3, carH)
                                )
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(car.x + carW/6, car.y - carH/2),
                                    size = Size(carW/3, carH)
                                )
                                val flashRed = (System.currentTimeMillis() / 200) % 2 == 0L
                                drawCircle(
                                    color = if (flashRed) Color.Red else Color.Blue,
                                    radius = 7f,
                                    center = Offset(car.x, car.y)
                                )
                            } else if (car.type == VehicleType.TANK) {
                                drawRoundRect(
                                    color = car.type.baseColor,
                                    topLeft = Offset(car.x - carW/2, car.y - carH/2 - 8f),
                                    size = Size(carW, carH + 16f),
                                    cornerRadius = CornerRadius(6f)
                                )
                                drawRoundRect(
                                    color = Color.Black,
                                    topLeft = Offset(car.x - carW/2 + 5f, car.y - carH/2 - 6f),
                                    size = Size(carW - 10f, 6f),
                                    cornerRadius = CornerRadius(2f)
                                )
                                drawRoundRect(
                                    color = Color.Black,
                                    topLeft = Offset(car.x - carW/2 + 5f, car.y + carH/2),
                                    size = Size(carW - 10f, 6f),
                                    cornerRadius = CornerRadius(2f)
                                )
                            } else {
                                drawRoundRect(
                                    color = car.type.baseColor,
                                    topLeft = Offset(car.x - carW/2, car.y - carH/2),
                                    size = Size(carW, carH),
                                    cornerRadius = CornerRadius(8f)
                                )
                            }

                            drawRect(
                                color = Color(0xAA87CEEB),
                                topLeft = Offset(car.x - carW * 0.15f, car.y - carH * 0.35f),
                                size = Size(carW * 0.35f, carH * 0.7f)
                            )

                            if (car.speed != 0f) {
                                val path = Path().apply {
                                    moveTo(car.x + carW/2, car.y - carH/3)
                                    lineTo(car.x + carW/2 + 100f, car.y - carH/3 - 40f)
                                    lineTo(car.x + carW/2 + 100f, car.y - carH/3 + 10f)
                                    close()
                                }
                                drawPath(path, color = Color(0x33FFFF00))

                                val path2 = Path().apply {
                                    moveTo(car.x + carW/2, car.y + carH/3)
                                    lineTo(car.x + carW/2 + 100f, car.y + carH/3 - 10f)
                                    lineTo(car.x + carW/2 + 100f, car.y + carH/3 + 40f)
                                    close()
                                }
                                drawPath(path2, color = Color(0x33FFFF00))
                            }
                        }

                        if (car.type == VehicleType.TANK) {
                            rotate(degrees = Math.toDegrees(p.angle.toDouble()).toFloat(), pivot = Offset(car.x, car.y)) {
                                drawCircle(color = Color(0xFF283B2A), radius = 26f, center = Offset(car.x, car.y))
                                drawRect(
                                    color = Color(0xFF283B2A),
                                    topLeft = Offset(car.x, car.y - 6f),
                                    size = Size(78f, 12f)
                                )
                            }
                        }
                    }
                }

                // 5. Draw NPCs (Extruded Cylindrical Pillars in 3D projection vs Flat circles)
                engine.npcs.toList().forEach { npc ->
                    val colorShirt = when (npc.type) {
                        NPCType.PEDESTRIAN -> Color(0xFF4682B4) // Civilian Blue
                        NPCType.POLICE -> Color(0xFF000080)     // Cop Navy Blue
                        NPCType.GANGSTER -> Color(0xFF800080)   // Gangster Purple
                        NPCType.MISSION_CONTACT -> Color(0xFFFF69B4) // Misty Pink
                    }

                    if (engine.use3DMode) {
                        // Floor circular drop shadow
                        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = 15f, center = Offset(npc.x, npc.y))

                        val scaleBody = 18f * engine.perspectiveFactor
                        val scaleHead = 33f * engine.perspectiveFactor

                        // Calculate projected 3D coordinates based on distance from focal zoom
                        val dxShift = npc.x - p.x
                        val dyShift = npc.y - p.y
                        val pBody = Offset(npc.x + dxShift * scaleBody, npc.y + dyShift * scaleBody)
                        val pHead = Offset(npc.x + dxShift * scaleHead, npc.y + dyShift * scaleHead)

                        // Torso columns
                        drawLine(
                            color = colorShirt,
                            start = Offset(npc.x, npc.y),
                            end = pBody,
                            strokeWidth = 33f,
                            cap = StrokeCap.Round
                        )

                        // Head ball
                        drawCircle(color = Color(0xFFFCD0A1), radius = 11f, center = pHead)

                        // Small weapon barrel hands pointing in 3D
                        val handsX = pBody.x + cos(npc.angle) * 15f
                        val handsY = pBody.y + sin(npc.angle) * 15f
                        drawCircle(color = Color(0xFFFCD0A1), radius = 5f, center = Offset(handsX, handsY))

                        // Small health indicator
                        if (npc.health < npc.maxHealth) {
                            val barX = pHead.x
                            val barY = pHead.y - 20f
                            drawRect(
                                color = Color.DarkGray,
                                topLeft = Offset(barX - 18f, barY),
                                size = Size(36f, 5f)
                            )
                            drawRect(
                                color = Color.Green,
                                topLeft = Offset(barX - 18f, barY),
                                size = Size(36f * (npc.health.toFloat() / npc.maxHealth), 5f)
                            )
                        }

                        // --- overhead labels plotted on 3D heads ---
                        val labelText = when (npc.type) {
                            NPCType.PEDESTRIAN -> "${npc.activityEmoji} ${npc.activityText}"
                            NPCType.GANGSTER -> "${npc.activityEmoji} ${npc.activityText}"
                            NPCType.POLICE -> if (engine.wantedStars > 0) "🚨 CHASE" else "👮 Patrol"
                            NPCType.MISSION_CONTACT -> " Misty 🗣️"
                        }
                        
                        val paintShadow = android.graphics.Paint().apply {
                            color = android.graphics.Color.parseColor("#E507080B")
                            textSize = 21f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                        val paintText = android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 20f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }

                        drawContext.canvas.nativeCanvas.drawText(labelText, pHead.x, pHead.y - 18f, paintShadow)
                        drawContext.canvas.nativeCanvas.drawText(labelText, pHead.x - 1f, pHead.y - 19f, paintText)

                    } else {
                        // flat standard fallback rendering
                        drawCircle(color = colorShirt, radius = 20f, center = Offset(npc.x, npc.y))
                        drawCircle(color = Color(0xFFFCD0A1), radius = 11f, center = Offset(npc.x, npc.y))

                        val armsX = npc.x + cos(npc.angle) * 16f
                        val armsY = npc.y + sin(npc.angle) * 16f
                        drawCircle(color = Color(0xFFFCD0A1), radius = 5f, center = Offset(armsX, armsY))

                        if (npc.health < npc.maxHealth) {
                            drawRect(
                                color = Color.DarkGray,
                                topLeft = Offset(npc.x - 20f, npc.y - 32f),
                                size = Size(40f, 6f)
                            )
                            drawRect(
                                color = Color.Green,
                                topLeft = Offset(npc.x - 20f, npc.y - 32f),
                                size = Size(40f * (npc.health.toFloat() / npc.maxHealth), 6f)
                            )
                        }

                        val labelText = when (npc.type) {
                            NPCType.PEDESTRIAN -> "${npc.activityEmoji} ${npc.activityText}"
                            NPCType.GANGSTER -> "${npc.activityEmoji} ${npc.activityText}"
                            NPCType.POLICE -> if (engine.wantedStars > 0) "🚨 CHASE" else "👮 Patrol"
                            NPCType.MISSION_CONTACT -> " Misty 🗣️"
                        }
                        
                        val paintShadow = android.graphics.Paint().apply {
                            color = android.graphics.Color.parseColor("#C0101115")
                            textSize = 21f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                        val paintText = android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 20f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }

                        drawContext.canvas.nativeCanvas.drawText(labelText, npc.x, npc.y - 40f, paintShadow)
                        drawContext.canvas.nativeCanvas.drawText(labelText, npc.x - 1f, npc.y - 41f, paintText)
                    }
                }

                // 6. Draw Player (Only if walking)
                if (!p.isDriving) {
                    if (engine.use3DMode) {
                        // Floor circular shadow
                        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = 15f, center = Offset(p.x, p.y))

                        // Project body and head coordinates (slid slightly screen-upwards for perfect angled camera look)
                        val dyShiftBody = -12f
                        val dyShiftHead = -24f
                        val pBody = Offset(p.x, p.y + dyShiftBody)
                        val pHead = Offset(p.x, p.y + dyShiftHead)

                        //Torso column (Green jacket)
                        drawLine(
                            color = Color(0xFF0D5F2C),
                            start = Offset(p.x, p.y),
                            end = pBody,
                            strokeWidth = 33f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color(0xFF1F1F1F),
                            radius = 17f,
                            center = pBody,
                            style = Stroke(width = 4f)
                        )

                        // Head
                        drawCircle(color = Color(0xFFFCD0A1), radius = 11.5f, center = pHead)

                        // Weapons arms pointing
                        val armAngle = p.angle
                        val armX = pBody.x + cos(armAngle) * 16f
                        val armY = pBody.y + sin(armAngle) * 16f
                        drawCircle(color = Color(0xFFFCD0A1), radius = 6f, center = Offset(armX, armY))

                        if (p.activeWeapon != WeaponType.FISTS) {
                            drawLine(
                                color = Color.Gray,
                                start = Offset(armX, armY),
                                end = Offset(armX + cos(armAngle) * 15f, armY + sin(armAngle) * 15f),
                                strokeWidth = 3.5f
                            )
                        }
                    } else {
                        drawCircle(color = Color(0xFF0D5F2C), radius = 20f, center = Offset(p.x, p.y))
                        drawCircle(color = Color(0xFFFCD0A1), radius = 12f, center = Offset(p.x, p.y))
                        drawCircle(color = Color(0xFF1F1F1F), radius = 20f, center = Offset(p.x, p.y), style = Stroke(width = 4f))

                        val armX = p.x + cos(p.angle) * 18f
                        val armY = p.y + sin(p.angle) * 18f
                        drawCircle(color = Color(0xFFFCD0A1), radius = 6f, center = Offset(armX, armY))

                        if (p.activeWeapon != WeaponType.FISTS) {
                            drawLine(
                                color = Color.Gray,
                                start = Offset(armX, armY),
                                end = Offset(armX + cos(p.angle) * 14f, armY + sin(p.angle) * 14f),
                                strokeWidth = 3f
                            )
                        }
                    }
                }

                // 7. Render Projectiles
                engine.projectiles.toList().forEach { proj ->
                    if (proj.isRocket) {
                        drawCircle(color = Color.Yellow, radius = 8f, center = Offset(proj.x, proj.y))
                        drawCircle(color = Color.Red, radius = 14f, center = Offset(proj.x, proj.y), style = Stroke(width = 2f))
                    } else {
                        drawLine(
                            color = Color(0xFFFFA500),
                            start = Offset(proj.x - proj.vx * 15f, proj.y - proj.vy * 15f),
                            end = Offset(proj.x, proj.y),
                            strokeWidth = 3f
                        )
                    }
                }

                // 8. Particles Engine
                engine.particles.toList().forEach { part ->
                    drawCircle(
                        color = part.color.copy(alpha = part.life),
                        radius = part.size * part.life,
                        center = Offset(part.x, part.y)
                    )
                }

                // 9. Draw Colombian Helicopter Catalina Boss (Flashing rotor blades)
                if (engine.heliSpawned) {
                    val hx = engine.heliX
                    val hy = engine.heliY
                    // Shadow silhouette underneath
                    drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = 45f, center = Offset(hx + 15f, hy + 25f))

                    // Heavy Steel Heli chassis
                    drawCircle(color = Color(0xFF4C4F5A), radius = 35f, center = Offset(hx, hy))
                    drawRect(color = Color(0xFF2E3036), topLeft = Offset(hx - 70f, hy - 10f), size = Size(80f, 20f))
                    
                    // Rotating main rotor dynamic line
                    val rotTime = (System.currentTimeMillis() / 40f).toFloat()
                    val rxOffset1 = cos(rotTime) * 110f
                    val ryOffset1 = sin(rotTime) * 110f
                    drawLine(
                        color = Color.White,
                        start = Offset(hx - rxOffset1, hy - ryOffset1),
                        end = Offset(hx + rxOffset1, hy + ryOffset1),
                        strokeWidth = 3f
                    )

                    // Tail blade
                    val trxOffset = cos(rotTime * 2) * 30f
                    val tryOffset = sin(rotTime * 2) * 30f
                    drawLine(
                        color = Color.LightGray,
                        start = Offset(hx - 70f - trxOffset, hy - tryOffset),
                        end = Offset(hx - 70f + trxOffset, hy + tryOffset),
                        strokeWidth = 2f
                    )

                    // Catalina Heli Boss Health status above
                    drawRect(color = Color.DarkGray, topLeft = Offset(hx - 50f, hy - 65f), size = Size(100f, 10f))
                    drawRect(color = Color.Red, topLeft = Offset(hx - 50f, hy - 65f), size = Size(100f * (engine.heliHealth / 200f), 10f))
                }
            } // END CAMERA TRANSLATION
            } // END OF CHASE_3D SPECIAL VIEW BRANCH

            // 10. HUD CHECKPOINT TARGET ARROWS
            // If the active target is out of screen boundaries, paint an arrow tracking it along the edge!
            if (engine.activeTargetX != -1f) {
                val dx = engine.activeTargetX - engine.player.x
                val dy = engine.activeTargetY - engine.player.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > 350f) {
                    val angle = atan2(dy, dx)
                    
                    // Put arrow vector 40dp away from screen margins
                    val bX = this.size.width / 2f + cos(angle) * (this.size.width * 0.38f)
                    val bY = this.size.height / 2f + sin(angle) * (this.size.height * 0.38f)

                    drawCircle(color = Color.Black, radius = 25f, center = Offset(bX, bY))
                    drawCircle(color = Color(0xFFDFCC33), radius = 25f, center = Offset(bX, bY), style = Stroke(width = 3f))

                    // Arrow triangle points
                    val pathArrow = Path().apply {
                        moveTo(bX + cos(angle) * 15f, bY + sin(angle) * 15f)
                        lineTo(bX + cos(angle + 2.4f) * 12f, bY + sin(angle + 2.4f) * 12f)
                        lineTo(bX + cos(angle - 2.4f) * 12f, bY + sin(angle - 2.4f) * 12f)
                        close()
                    }
                    drawPath(pathArrow, color = Color(0xFFDFCC33))
                }
            }
        } // END CANVAS

        // ==========================================
        // 11. HUD HUD LAYER CARD OVERLAYS
        // ==========================================
        HudOverlayPanel(engine = engine, onQuit = onQuit)

        // ==========================================
        // 12. CONTROLS FOOTER AND JOYSTICK Overlay
        // ==========================================
        ControlPadsOverlaySection(engine = engine)

        // ==========================================
        // 13. AMMU-NATION BUY SHOP POPUP
        // ==========================================
        AmmuNationDialogTrigger(engine = engine)

        // ==========================================
        // 14. PLAY BRIEFS MODALS
        // ==========================================
        MissionBriefingOverlay(engine = engine)

        // ==========================================
        // 15. WASTED OR BUSTED SCREENS RE-SPAWNER
        // ==========================================
        WastedBustedOverlays(engine = engine)

        // ==========================================
        // 16. VICTORY ENTHRONED ENDING DIALOG
        // ==========================================
        VictoryCampaignOverlay(engine = engine, onQuit = onQuit)
    }
}

// THE COMPLEX MULTI-COMPACT HUD PANEL
@Composable
fun HudOverlayPanel(engine: GtaEngine, onQuit: () -> Unit) {
    val p = engine.player
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .pointerInput(Unit) {} // Avoid clicks falling to back canvas
    ) {
        
        // --- TOP-LEFT STATS AND CIRCULAR MINI MAP ---
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .wrapContentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Render beautiful circular mini-map card
            Box(
                modifier = Modifier
                    .size(115.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F1015))
                    .border(2.5.dp, Color(0xFFDFCC33), CircleShape)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val mapRadius = this.size.width / 2f
                    // Center represents the player position
                    // Draw nearby blocks
                    val scaling = mapRadius / 1500f // Scaling factor representing view distance

                    // Map grid lines
                    for (x in 0 until MAP_GRID_SIZE) {
                        for (y in 0 until MAP_GRID_SIZE) {
                            val tile = engine.getTileBase(x, y)
                            if (tile == TileType.ROAD || tile == TileType.BUILDING) {
                                // Position relative to player
                                val cellX = x * TILE_SIZE + TILE_SIZE/2f
                                val cellY = y * TILE_SIZE + TILE_SIZE/2f

                                val rx = (cellX - p.x) * scaling + mapRadius
                                val ry = (cellY - p.y) * scaling + mapRadius

                                val sizeOnMini = TILE_SIZE * scaling

                                if (tile == TileType.ROAD) {
                                    drawRect(
                                        color = Color(0xFF4C4F5A),
                                        topLeft = Offset(rx - sizeOnMini/2f, ry - sizeOnMini/2f),
                                        size = Size(sizeOnMini, sizeOnMini)
                                    )
                                } else if (tile == TileType.BUILDING) {
                                    drawRect(
                                        color = Color(0xFFFF007F),
                                        topLeft = Offset(rx - sizeOnMini/2f, ry - sizeOnMini/2f),
                                        size = Size(sizeOnMini, sizeOnMini),
                                        style = Stroke(width = 1f)
                                    )
                                }
                            }
                        }
                    }

                    // Draw static Phone booth / Pay N Spray blips
                    val pbX = (15 * TILE_SIZE + 150f - p.x) * scaling + mapRadius
                    val pbY = (15 * TILE_SIZE + 150f - p.y) * scaling + mapRadius
                    drawCircle(color = Color.Yellow, radius = 5f, center = Offset(pbX, pbY))

                    val pnsX = (25 * TILE_SIZE + 150f - p.x) * scaling + mapRadius
                    val pnsY = (10 * TILE_SIZE + 150f - p.y) * scaling + mapRadius
                    drawCircle(color = Color.Cyan, radius = 5.5f, center = Offset(pnsX, pnsY))

                    // Draw Active Checkpoint Yellow Blip on Mini-map
                    if (engine.activeTargetX != -1f) {
                        val tX = (engine.activeTargetX - p.x) * scaling + mapRadius
                        val tY = (engine.activeTargetY - p.y) * scaling + mapRadius
                        // Restrict blip to remain floating inside map borders
                        val bDist = sqrt((tX - mapRadius).pow(2) + (tY - mapRadius).pow(2))
                        val bxFinal = if (bDist < mapRadius - 8f) tX else mapRadius + (tX - mapRadius)/bDist * (mapRadius - 8f)
                        val byFinal = if (bDist < mapRadius - 8f) tY else mapRadius + (tY - mapRadius)/bDist * (mapRadius - 8f)
                        
                        drawCircle(color = Color(0xFF00FFCC), radius = 6.5f, center = Offset(bxFinal, byFinal))
                    }

                    // Circle center represents player direction triangle
                    val arrowLength = 9f
                    val arrowAngle = p.angle
                    val p1 = Offset(mapRadius + cos(arrowAngle) * (arrowLength * 1.5f), mapRadius + sin(arrowAngle) * (arrowLength * 1.5f))
                    val p2 = Offset(mapRadius + cos(arrowAngle + 2.5f) * arrowLength, mapRadius + sin(arrowAngle + 2.5f) * arrowLength)
                    val p3 = Offset(mapRadius + cos(arrowAngle - 2.5f) * arrowLength, mapRadius + sin(arrowAngle - 2.5f) * arrowLength)
                    val pPath = Path().apply {
                        moveTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                        close()
                    }
                    drawPath(pPath, color = Color.Green)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Text metadata bar
            Column {
                Text(
                    text = "LIBERTY HARBOR",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = String.format("%02d:%02d", engine.systemTimeHours, engine.systemTimeMinutes),
                    color = Color(0xFFDFCC33),
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp
                )
                // Quit btn
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(Color(0xFF8B0000), RoundedCornerShape(4.dp))
                        .clickable { onQuit() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("ABORT GAME", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- TOP-RIGHT STATISTICAL COUNTER AND RETRO STAR CHECKS ---
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End
        ) {
            // Money Pixel Green Counter
            Text(
                text = String.format("$%08d", engine.scoreCash),
                fontSize = 25.sp,
                color = Color(0xFF00FF55),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .background(Color(0xE8141416), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            
            // Health heart and Armor Bar Overlay
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 5.dp)) {
                // Heart HP symbol
                Text("❤️", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(13.dp)
                        .background(Color.DarkGray, RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(110.dp * (p.health / 100f))
                            .background(Color(0xFFFF3333), RoundedCornerShape(2.dp))
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                Text("🛡️", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(13.dp)
                        .background(Color.DarkGray, RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(110.dp * (p.armor / 100f))
                            .background(Color(0xFF00BFFF), RoundedCornerShape(2.dp))
                    )
                }
            }

            // Flashing Wanted Rating Stars
            Row(modifier = Modifier.padding(top = 8.dp)) {
                for (s in 1..6) {
                    val active = s <= engine.wantedStars
                    // Glow if active
                    val starColor = if (active) Color(0xFFDFCC33) else Color.DarkGray
                    Text(
                        text = "⭐",
                        color = starColor,
                        fontSize = 17.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 1.dp)
                    )
                }
            }

            // Quick Weapon Card Picker (Click to Cycle weapon!)
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xE01C1D25))
                    .border(2.dp, Color(0xFF00FFCC), RoundedCornerShape(8.dp))
                    .clickable {
                        // Cycle Weapons owned in inventory!
                        val keys = p.weaponsInventory.keys.toList()
                        val currIdx = keys.indexOf(p.activeWeapon)
                        val nextIdx = (currIdx + 1) % keys.size
                        p.activeWeapon = keys[nextIdx]
                        RetroSoundSynth.playSuppressed()
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = p.activeWeapon.icon, fontSize = 24.sp)
                    val ammo = p.weaponsInventory[p.activeWeapon] ?: 0
                    val ammoStr = if (ammo == -1) "∞" else ammo.toString()
                    Text(text = ammoStr, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- 3D GRAPHICS CUSTOMIZER PANEL ---
        var showGraphicsConfig by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = if (showGraphicsConfig) 215.dp else 205.dp)
                .width(200.dp)
                .background(Color(0xE0121319), RoundedCornerShape(10.dp))
                .border(1.5.dp, Color(0xFF00FFCC), RoundedCornerShape(10.dp))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎥 3D GRAPHICS PANEL",
                    fontSize = 10.sp,
                    color = Color(0xFF00FFCC),
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Box(
                    modifier = Modifier
                        .background(Color(0xFF202230), RoundedCornerShape(4.dp))
                        .clickable { showGraphicsConfig = !showGraphicsConfig }
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showGraphicsConfig) "HIDE" else "SHOW",
                        fontSize = 8.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showGraphicsConfig) {
                Spacer(modifier = Modifier.height(6.dp))

                // Camera Mode Selection
                Text(text = "SELECT VIEW PERSPECTIVE:", fontSize = 9.sp, color = Color.LightGray, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(4.dp))
                
                // Route classic 2D option
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (engine.cameraViewMode == CameraViewMode.CLASSIC_2D) Color(0xFF00FFCC) else Color(0xFF202230),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable {
                            engine.cameraViewMode = CameraViewMode.CLASSIC_2D
                            engine.use3DMode = false
                            RetroSoundSynth.playSuppressed()
                        }
                        .padding(vertical = 5.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "1. Classic 2D (Top-Down)",
                        fontSize = 9.sp,
                        color = if (engine.cameraViewMode == CameraViewMode.CLASSIC_2D) Color.Black else Color.White,
                        fontWeight = FontWeight.Black
                    )
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Route radial 3D option
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (engine.cameraViewMode == CameraViewMode.RADIAL_3D) Color(0xFF00FFCC) else Color(0xFF202230),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable {
                            engine.cameraViewMode = CameraViewMode.RADIAL_3D
                            engine.use3DMode = true
                            RetroSoundSynth.playSuppressed()
                        }
                        .padding(vertical = 5.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "2. Radial 3D (Bird's Eye)",
                        fontSize = 9.sp,
                        color = if (engine.cameraViewMode == CameraViewMode.RADIAL_3D) Color.Black else Color.White,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                
                // Route chase 3D option
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (engine.cameraViewMode == CameraViewMode.CHASE_3D) Color(0xFF00FFCC) else Color(0xFF202230),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable {
                            engine.cameraViewMode = CameraViewMode.CHASE_3D
                            engine.use3DMode = true
                            RetroSoundSynth.playSuppressed()
                        }
                        .padding(vertical = 5.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "3. GTA III Chase 3D (3rd-Person) 📸",
                        fontSize = 9.sp,
                        color = if (engine.cameraViewMode == CameraViewMode.CHASE_3D) Color.Black else Color.White,
                        fontWeight = FontWeight.Black
                    )
                }

                if (engine.use3DMode) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Skyscraper heights slider
                    Text(
                        text = "Skyline Height Ratio: ${String.format("%.1f", engine.buildingHeightMultiplier)}x",
                        fontSize = 9.sp,
                        color = Color.LightGray
                    )
                    Slider(
                        value = engine.buildingHeightMultiplier,
                        onValueChange = { engine.buildingHeightMultiplier = it },
                        valueRange = 0.4f..2.5f,
                        colors = SliderDefaults.colors(
                            inactiveTrackColor = Color.DarkGray,
                            activeTrackColor = Color(0xFFDFCC33),
                            thumbColor = Color(0xFFDFCC33)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Perspective stretch slider
                    Text(
                        text = "Perspective Stretch: ${String.format("%.4f", engine.perspectiveFactor)}",
                        fontSize = 9.sp,
                        color = Color.LightGray
                    )
                    Slider(
                        value = engine.perspectiveFactor,
                        onValueChange = { engine.perspectiveFactor = it },
                        valueRange = 0.0008f..0.0030f,
                        colors = SliderDefaults.colors(
                            inactiveTrackColor = Color.DarkGray,
                            activeTrackColor = Color(0xFF00FFCC),
                            thumbColor = Color(0xFF00FFCC)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                }
            }
        }

        // --- SUB-DIALOG FOR CURRENT RETRO RADIO CHIP PLAYERS ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 120.dp)
                .background(Color(0xB0171822), RoundedCornerShape(8.dp))
                .border(1.dp, Color(0xFFDFCC33), RoundedCornerShape(8.dp))
                .clickable {
                    engine.currentRadioStation = (engine.currentRadioStation + 1) % engine.radioStations.size
                    RetroSoundSynth.playCarHorn()
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "📻 STATION TUNER", fontSize = 9.sp, color = Color(0xFF00FFCC), fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = engine.radioStations[engine.currentRadioStation],
                fontSize = 11.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            // Animated visual audio beats
            Row(modifier = Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.Center) {
                for (i in 0..4) {
                    val h = remember { Animatable(3f) }
                    LaunchedEffect(engine.currentRadioStation) {
                        while (true) {
                            h.animateTo(
                                targetValue = Random.nextFloat() * 12f + 2f,
                                animationSpec = tween(durationMillis = 150 + i * 20, easing = LinearEasing)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .width(2.dp)
                            .height(h.value.dp)
                            .background(Color(0xFF00FFCC))
                    )
                }
            }
        }

        // --- MIDDLE MISSION STATUS BLOCK PROMPTS ---
        if (engine.currentMissionId != MissionId.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xC0000F3A))
                    .border(1.5.dp, Color(0xFF00FFCC), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MISSION: " + engine.currentMissionId.displayName.uppercase(),
                            fontSize = 11.sp,
                            color = Color(0xFFDFCC33),
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        if (engine.missionTimer > 0) {
                            Text(
                                text = "⏱️ ${engine.missionTimer}s",
                                fontSize = 12.sp,
                                color = Color.Red,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = engine.missionStatusText,
                        fontSize = 12.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // --- FLOATING FEEDBACK COMBAT TEXT ANIMATOR ---
        engine.floatingTexts.toList().forEach { t ->
            Box(
                modifier = Modifier
                    .offset(x = 100.dp, y = (400 - t.y / 15f).dp) // Adjust based on scaling
                    .alpha(t.life)
                    .padding(4.dp)
            ) {
                Text(
                    text = t.text,
                    color = t.color,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// ON-SCREEN GAMEPADS: LEFT VALVE JOYSTICK AND RIGHT CONTROLS CARD
@Composable
fun ControlPadsOverlaySection(engine: GtaEngine) {
    val coroutineScope = rememberCoroutineScope()
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val maxDragLimit = 90f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        
        // --- LEFT VIRTUAL JOYSTICK CONTROLLER ---
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(160.dp)
                .background(Color(0x33FFFFFF), CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragOffset = Offset.Zero },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nextOffset = dragOffset + dragAmount
                            val dist = sqrt(nextOffset.x * nextOffset.x + nextOffset.y * nextOffset.y)
                            dragOffset = if (dist < maxDragLimit) {
                                nextOffset
                            } else {
                                Offset(nextOffset.x / dist * maxDragLimit, nextOffset.y / dist * maxDragLimit)
                            }

                            // Inject coordinates normalized back to engine
                            engine.setJoystickInput(
                                dragOffset.x / maxDragLimit,
                                dragOffset.y / maxDragLimit
                            )
                        },
                        onDragEnd = {
                            dragOffset = Offset.Zero
                            engine.setJoystickInput(0f, 0f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Little central knob
            Box(
                modifier = Modifier
                    .offset(x = (dragOffset.x / 1.5f).dp, y = (dragOffset.y / 1.5f).dp)
                    .size(54.dp)
                    .background(Color(0x90FFFFFF), CircleShape)
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        // --- RIGHT ACTION COMBAT CONTROLLERS CARD ---
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .wrapContentSize(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // 🚪 JACK DOOR / VEHICLE STEAL BUTTON
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Color(0xE01C1D25), CircleShape)
                    .border(2.5.dp, Color(0xFFDFCC33), CircleShape)
                    .clickable { engine.toggleVehicleEnterExit() },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🚪", fontSize = 28.sp)
            }

            // HORN BUTTON
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0xE01C1D25), CircleShape)
                    .border(2.dp, Color.LightGray, CircleShape)
                    .clickable { RetroSoundSynth.playCarHorn() },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🔊", fontSize = 18.sp)
            }

            // 🔫 PRIMARY ACTION BUTTON: STRIKE / FIRE
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(Color(0xE8D3133C), CircleShape)
                    .border(3.dp, Color.White, CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { engine.isFiring = true },
                            onDrag = { _, _ -> },
                            onDragEnd = { engine.isFiring = false }
                        )
                    }
                    .clickable {
                        // Click is single tap fire response
                        engine.isFiring = true
                        coroutineScope.launch {
                            delay(150)
                            engine.isFiring = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "🔫", fontSize = 28.sp)
                    Text(text = "FIRE", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// DIALOG SENSITIVE AMMU-NATION SELECTOR POPUP
@Composable
fun AmmuNationDialogTrigger(engine: GtaEngine) {
    val p = engine.player
    // Evaluate if player is on foot in cell [10, 25] AmmuNation
    val cx = (p.x / TILE_SIZE).toInt()
    val cy = (p.y / TILE_SIZE).toInt()
    val nearAmmu = cx == 10 && cy == 25 && !p.isDriving

    AnimatedVisibility(
        visible = nearAmmu,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = Modifier.fillMaxWidth().wrapContentHeight()
    ) {
        Column(
            modifier = Modifier
                .padding(top = 110.dp, start = 16.dp, end = 16.dp)
                .background(Color(0xEA111422), RoundedCornerShape(12.dp))
                .border(2.dp, Color.Red, RoundedCornerShape(12.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🧱 AMMU-NATION ARMORY CO.",
                color = Color.Red,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Pistol buy
                WeaponBuyCard(type = WeaponType.PISTOL, cost = 250, onClick = { engine.buyWeaponFromAmmu(WeaponType.PISTOL) })
                WeaponBuyCard(type = WeaponType.SMG, cost = 750, onClick = { engine.buyWeaponFromAmmu(WeaponType.SMG) })
                WeaponBuyCard(type = WeaponType.SHOTGUN, cost = 1500, onClick = { engine.buyWeaponFromAmmu(WeaponType.SHOTGUN) })
            }
            Text(text = "Step away from counter to close merchant interface.", fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@Composable
fun RowScope.WeaponBuyCard(type: WeaponType, cost: Int, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2F3C)),
        modifier = Modifier
            .weight(1.0f)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = type.icon, fontSize = 22.sp)
            Text(text = type.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(text = "$$cost", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.Green)
        }
    }
}

// CHRONICLE DETAILS MODALS BEFORE STARTING CHECKS
@Composable
fun MissionBriefingOverlay(engine: GtaEngine) {
    val showBrief = engine.showBriefScreen
    if (showBrief != null) {
        AlertDialog(
            onDismissRequest = { engine.showBriefScreen = null },
            title = {
                Text(
                    text = "LIBERTY TELECOM DISPATCH",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFDFCC33)
                )
            },
            text = {
                Column {
                    Text(text = "CONTACT BRIEF: " + showBrief.displayName, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = showBrief.description, color = Color.LightGray, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "ESTIMATED PAYMENT PAYOUT: $${showBrief.reward}", color = Color.Green, fontWeight = FontWeight.Black)
                }
            },
            confirmButton = {
                Button(
                    onClick = { engine.startMission(showBrief) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC))
                ) {
                    Text("ACCEPT BRIEF", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { engine.showBriefScreen = null }) {
                    Text("DECLINE BRIEF", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color(0xFF1E212D),
            textContentColor = Color.White
        )
    }

    // Trigger phone call ring if standing near ring booth (15, 15) and NO mission active
    val px = engine.player.x
    val py = engine.player.y
    val nearPhone = (px / TILE_SIZE).toInt() == 15 && (py / TILE_SIZE).toInt() == 15
    if (nearPhone && engine.currentMissionId == MissionId.NONE && engine.showBriefScreen == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xEB010323)),
                modifier = Modifier
                    .border(2.dp, Color(0xFFDFCC33), RoundedCornerShape(12.dp))
                    .width(280.dp)
                    .clickable {
                        // Pick ringing phone! Launch next logical mission chronicles
                        val mSeq = listOf(
                            MissionId.LUIGI_GIRLS,
                            MissionId.PUMP_ACTION,
                            MissionId.GETAWAY,
                            MissionId.DECOY,
                            MissionId.FINAL_EXCHANGE
                        )
                        engine.selectMission(mSeq.random())
                    }
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "📞 TELEPHONE IS RINGING!", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFFDFCC33))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Stand on the yellow ring. Tap here to answer the payphone!", fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ENHANCED WASTED OR BUSTED GAME-OVER RETRO CARD DISPLAY WITH RESPONDER CONTROLS
@Composable
fun WastedBustedOverlays(engine: GtaEngine) {
    val isW = engine.isWasted
    val isB = engine.isBusted
    
    if (isW || isB) {
        val label = if (isW) "WASTED" else "BUSTED"
        val brushColor = if (isW) {
            Brush.verticalGradient(listOf(Color(0xFF8B0000), Color(0xFF2C0202)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF1E90FF), Color(0xFF031422)))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(brushColor)
                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    fontSize = 44.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = if (isW) "You flatlined on Liberty pavement. Portland hospital medics recovered your body for premium treatment fee of $300!" 
                           else "Locked up behind iron bar walls. Liberty PD seized all your current arsenal and billed $500 bribe settlement!",
                    fontSize = 13.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                Button(
                    onClick = {
                        if (isW) engine.respawnAtHospital() 
                        else engine.respawnAtPoliceStation()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                ) {
                    Text(
                        text = if (isW) "RECOVER @ HOSPITAL ($300)" else "SETTLE BAIL @ STATION ($500)",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// VICTORY SCREEN OVERLAYS WITH RE-LOAD STATS
@Composable
fun VictoryCampaignOverlay(engine: GtaEngine, onQuit: () -> Unit) {
    if (engine.gameCompleted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(340.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF283B2A), Color(0xFF0D1C10))))
                    .border(3.dp, Color(0xFFDFCC33), RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "👑", fontSize = 60.sp)
                Text(
                    text = "LIBERTY KING",
                    fontSize = 32.sp,
                    color = Color(0xFFDFCC33),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "CAMPAIGN COMPLETED!",
                    fontSize = 14.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = "Catalina is defeated in a blaze of fireworks! You destroyed Colombian Cartel hubs and achieved the supreme rank of Portland Underworld Boss!",
                    fontSize = 13.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                Button(
                    onClick = {
                        engine.resetGameWorld()
                        onQuit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDFCC33))
                ) {
                    Text(text = "RE-PLAY CAMPAIGN", color = Color.Black, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

// Canvas Helpers
fun DrawScope.drawSolidQuad(p1: Offset, p2: Offset, p3: Offset, p4: Offset, color: Color) {
    val quadPath = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(quadPath, color)
}

fun DrawScope.drawDashedLine(color: Color, start: Offset, end: Offset) {
    val dashLength = 20f
    val gapLength = 15f
    var currentOffset = 0f
    val lineVector = end - start
    val lineLength = lineVector.getDistance()
    val direction = lineVector / lineLength

    while (currentOffset < lineLength) {
        val dashStart = start + direction * currentOffset
        val dashEnd = start + direction * (currentOffset + dashLength).coerceAtMost(lineLength)
        drawLine(color = color, start = dashStart, end = dashEnd, strokeWidth = 3f)
        currentOffset += dashLength + gapLength
    }
}

// Simple background Scanlines grid for Retro game feeling
fun Modifier.paintScanlines(): Modifier = this.drawBehind {
    val density = 8f
    var y = 0f
    while (y < this.size.height) {
        drawLine(
            color = Color.Black.copy(alpha = 0.15f),
            start = Offset(0f, y),
            end = Offset(this.size.width, y),
            strokeWidth = 2f
        )
        y += density
    }
}
